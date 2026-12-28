package cn.edu.hebtu.publicity.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 外部官网对接配置。
 * <p>对接官网系统集成接口 /api/v1/integration/articles（HMAC-SHA256 签名鉴权，无需登录）。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.official-site")
public class OfficialSiteProperties {

    /**
     * 是否启用官网对接。未配置 baseUrl/clientId/keyId/secret 时自动禁用。
     */
    private boolean enabled = false;

    /**
     * 官网 API 基础地址，如 https://xxx.hebtu.edu.cn。
     */
    private String baseUrl;

    /**
     * 集成凭证：客户端标识。
     */
    private String clientId;

    /**
     * 集成凭证：密钥标识。
     */
    private String keyId;

    /**
     * 集成凭证：Base64 编码的 32 字节 HMAC 密钥（计算签名前需 Base64 解码）。
     */
    private String secret;

    /**
     * HTTP 调用超时（秒）。
     */
    private int timeoutSeconds = 20;
}
