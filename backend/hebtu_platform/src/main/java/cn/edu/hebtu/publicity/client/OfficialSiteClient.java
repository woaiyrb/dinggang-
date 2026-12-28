package cn.edu.hebtu.publicity.client;

import cn.edu.hebtu.publicity.config.OfficialSiteProperties;
import cn.edu.hebtu.publicity.entity.dto.official.OfficialSiteArticleSaveDTO;
import cn.edu.hebtu.publicity.entity.vo.official.OfficialSiteArticleVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

/**
 * 外部官网对接客户端（系统集成接口）。
 * <p>对接官网 POST /api/v1/integration/articles，采用 HMAC-SHA256 签名鉴权，无需登录。
 * 请求体只序列化一次，对实际发送的 UTF-8 字节计算 SHA-256 摘要后签名；
 * 超时重试时复用相同幂等键与请求体字节，仅更新时间戳/nonce/签名。</p>
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class OfficialSiteClient {

    private static final String INTEGRATION_PATH = "/api/v1/integration/articles";

    private static final String SIGNING_ALGORITHM = "DGB-HMAC-SHA256-V1";

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private final OfficialSiteProperties properties;

    /**
     * 懒构建 RestClient（仅在启用且首次调用时创建），避免未配置时启动失败。
     */
    private volatile RestClient restClient;

    /**
     * Jackson 3 默认忽略未知属性，无需额外配置。
     */
    private final JsonMapper jsonMapper = new JsonMapper();

    /**
     * 发布文章到官网（系统集成接口，调用成功后官网直接发布）。
     *
     * @param saveDTO        文章数据
     * @param idempotencyKey 幂等键（业务唯一标识，如 article-{稿件ID}），重试时复用
     * @return 官网创建出的文章信息（含官网侧 articleId）
     */
    public OfficialSiteArticleVO publishArticle(OfficialSiteArticleSaveDTO saveDTO, String idempotencyKey) {
        ensureEnabled();
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "官网发布幂等键不能为空");
        }

        // 请求体只序列化一次：签名摘要与实际发送字节必须完全一致
        String bodyJson;
        try {
            bodyJson = jsonMapper.writeValueAsString(saveDTO);
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网发布请求体序列化失败：" + ex.getMessage());
        }

        // 超时重试一次：相同幂等键 + 相同请求体字节，新时间戳/nonce/签名
        try {
            return doPublish(bodyJson, idempotencyKey);
        } catch (BusinessException ex) {
            if (ex.getMessage() != null && ex.getMessage().contains("官网发布请求超时")) {
                log.warn("官网发布请求超时，使用相同幂等键重试一次");
                return doPublish(bodyJson, idempotencyKey);
            }
            throw ex;
        }
    }

    /**
     * 是否已启用官网对接。
     */
    public boolean isEnabled() {
        return properties.isEnabled()
            && StringUtils.hasText(properties.getBaseUrl())
            && StringUtils.hasText(properties.getClientId())
            && StringUtils.hasText(properties.getKeyId())
            && StringUtils.hasText(properties.getSecret());
    }

    // ---------------------------------------------------------------------
    // 内部实现
    // ---------------------------------------------------------------------

    private OfficialSiteArticleVO doPublish(String bodyJson, String idempotencyKey) {
        String bodySha256 = sha256Hex(bodyJson.getBytes(StandardCharsets.UTF_8));
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = UUID.randomUUID().toString();

        String signature = sign(timestamp, nonce, idempotencyKey, bodySha256);

        String rawBody;
        HttpStatusCode[] capturedStatus = new HttpStatusCode[1];
        String[] capturedErrorBody = new String[1];
        try {
            rawBody = restClient().post()
                .uri(INTEGRATION_PATH)
                .header("X-DGB-Client-Id", properties.getClientId())
                .header("X-DGB-Key-Id", properties.getKeyId())
                .header("X-DGB-Timestamp", timestamp)
                .header("X-DGB-Nonce", nonce)
                .header("X-DGB-Idempotency-Key", idempotencyKey)
                .header("X-DGB-Signature", "v1=" + signature)
                .contentType(MediaType.APPLICATION_JSON)
                .body(bodyJson)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, resp) -> {
                    capturedStatus[0] = resp.getStatusCode();
                    try {
                        capturedErrorBody[0] = new String(resp.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    } catch (Exception e) {
                        capturedErrorBody[0] = "(无法读取响应体)";
                    }
                })
                .body(String.class);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("官网发布请求异常", ex);
            String message = ex.getMessage() == null ? "" : ex.getMessage().toLowerCase();
            if (message.contains("timeout") || message.contains("timed out")) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网发布请求超时");
            }
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网发布请求异常：" + ex.getMessage());
        }

        if (capturedStatus[0] != null) {
            int status = capturedStatus[0].value();
            log.error("官网发布 HTTP 错误：status={}, body={}", status, capturedErrorBody[0]);
            throw translateHttpError(status, capturedErrorBody[0]);
        }

        if (!StringUtils.hasText(rawBody)) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网发布返回空响应");
        }
        log.info("官网发布原始响应：{}", rawBody);

        return parseSuccessResponse(rawBody);
    }

    private BusinessException translateHttpError(int status, String errorBody) {
        String msg = extractMsg(errorBody);
        return switch (status) {
            case 400 -> new BusinessException(ResultCode.BAD_REQUEST,
                "官网发布参数错误：" + (msg != null ? msg : errorBody));
            case 401 -> new BusinessException(ResultCode.INTERNAL_ERROR,
                "官网接口鉴权失败，请检查 ClientId/KeyId/Secret 及服务器时间同步");
            case 405 -> new BusinessException(ResultCode.BAD_REQUEST, "官网发布请求方法错误");
            case 409 -> new BusinessException(ResultCode.CONFLICT,
                "官网幂等键冲突：相同文章标识但请求内容有变化");
            case 413 -> new BusinessException(ResultCode.BAD_REQUEST, "官网文章内容过大（超出 200 万字符限制）");
            case 503 -> new BusinessException(ResultCode.INTERNAL_ERROR, "官网鉴权服务暂时不可用，请稍后重试");
            default -> new BusinessException(ResultCode.INTERNAL_ERROR,
                "官网发布失败：HTTP " + status + " - " + (msg != null ? msg : errorBody));
        };
    }

    private OfficialSiteArticleVO parseSuccessResponse(String rawBody) {
        try {
            JsonNode root = jsonMapper.readTree(rawBody);
            Integer code = root.has("code") && !root.get("code").isNull() ? root.get("code").asInt() : null;
            String msg = root.has("msg") && !root.get("msg").isNull() ? root.get("msg").asText() : null;
            JsonNode dataNode = root.get("data");

            if (code == null || code != 200) {
                log.error("官网发布失败：code={}, msg={}", code, msg);
                throw new BusinessException(ResultCode.INTERNAL_ERROR,
                    "官网发布失败：" + (msg == null ? "code=" + code : msg));
            }
            if (dataNode == null || dataNode.isNull()) {
                throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网发布返回空 data");
            }
            return jsonMapper.treeToValue(dataNode, OfficialSiteArticleVO.class);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("官网发布响应解析失败", ex);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网发布响应解析失败：" + ex.getMessage());
        }
    }

    /**
     * 计算签名：HMAC-SHA256（密钥为 Base64 解码后的 32 字节），小写十六进制输出。
     */
    private String sign(String timestamp, String nonce, String idempotencyKey, String bodySha256) {
        String signingText = String.join("\n",
            SIGNING_ALGORITHM,
            properties.getClientId(),
            properties.getKeyId(),
            "POST",
            INTEGRATION_PATH,
            timestamp,
            nonce,
            idempotencyKey,
            bodySha256
        );
        try {
            byte[] secretBytes = Base64.getDecoder().decode(properties.getSecret());
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            byte[] signatureBytes = mac.doFinal(signingText.getBytes(StandardCharsets.UTF_8));
            return toLowercaseHex(signatureBytes);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网 Secret 不是合法的 Base64 字符串，请检查配置");
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "官网签名计算失败：" + ex.getMessage());
        }
    }

    private String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return toLowercaseHex(digest.digest(bytes));
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "SHA-256 摘要计算失败：" + ex.getMessage());
        }
    }

    private String toLowercaseHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private String extractMsg(String errorBody) {
        if (errorBody == null) {
            return null;
        }
        try {
            JsonNode root = jsonMapper.readTree(errorBody);
            return root.has("msg") && !root.get("msg").isNull() ? root.get("msg").asText() : null;
        } catch (Exception ex) {
            return null;
        }
    }

    private void ensureEnabled() {
        if (!isEnabled()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "官网对接未启用，请检查 app.official-site 配置");
        }
    }

    private RestClient restClient() {
        if (restClient != null) {
            return restClient;
        }
        synchronized (this) {
            if (restClient != null) {
                return restClient;
            }
            restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .requestFactory(new org.springframework.http.client.SimpleClientHttpRequestFactory() {
                    {
                        setConnectTimeout((int) Duration.ofSeconds(properties.getTimeoutSeconds()).toMillis());
                        setReadTimeout((int) Duration.ofSeconds(properties.getTimeoutSeconds()).toMillis());
                    }
                })
                .build();
            return restClient;
        }
    }
}
