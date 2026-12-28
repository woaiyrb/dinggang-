package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.SensitiveAiProperties;
import cn.edu.hebtu.publicity.entity.enums.CheckType;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import cn.edu.hebtu.publicity.entity.vo.SensitiveWordVO;
import cn.edu.hebtu.publicity.mapper.SensitiveWordMapper;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 使用 SiliconFlow OpenAI 兼容接口执行基于管理规则的语义审核。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SiliconFlowSensitiveAiCheckService implements SensitiveAiCheckService {

    private static final String CHAT_COMPLETIONS_PATH = "/v1/chat/completions";
    private static final String SYSTEM_PROMPT = """
        你是宣传稿件内容审核员。你只能依据下方管理员启用的审核规则判断用户稿件，不得自行增加规则。
        必须返回严格 JSON，不得包含 Markdown、思考过程或额外文字。
        返回格式：
        {"issues":[{"rule_id":123,"rule":"命中的完整规则原文","text":"稿件中实际命中的连续原文片段","suggestion":"面向投稿人的修改建议"}]}
        未命中任何规则时返回 {"issues":[]}。
        顶层只能有 issues 字段，issues 必须始终是 JSON 数组，不得改名为 violations、results、data 或其他名称。
        text 必须逐字复制用户稿件中的连续原文，不得添加引号、概括、改写或虚构；rule_id 必须是给定规则列表中的 JSON 整数，不得使用字符串。
        """;
    private static final String RESPONSE_REPAIR_PROMPT = """

        上一次返回未通过系统校验。请重新审核，并特别确认：
        1. rule_id 必须来自上方规则列表；
        2. text 必须从用户稿件中逐字连续复制，保留原有标点、下划线和其他模板分隔符；
        3. 不得概括、改写或补充稿件中不存在的文字。
        """;

    private final SensitiveAiProperties properties;
    private final SensitiveWordMapper sensitiveWordMapper;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Override
    public List<ContentCheckIssueVO> check(String text) {
        if (!StringUtils.hasText(text)) {
            return List.of();
        }
        validateConfiguration();
        List<SensitiveWordVO> rules = sensitiveWordMapper.selectActiveRules();
        if (rules.isEmpty()) {
            return List.of();
        }
        try {
            String systemPrompt = buildSystemPrompt(rules);
            log.info("Starting AI content review with {} active rules and {} content characters", rules.size(), text.length());
            String response = callModelWithRetry(systemPrompt, text);
            try {
                return parseIssues(response, rules, text);
            } catch (Exception firstParseException) {
                log.warn(
                    "AI content review response failed validation; requesting one corrected response. cause={}: {}",
                    firstParseException.getClass().getSimpleName(),
                    firstParseException.getMessage()
                );
                String repairedResponse = callModelWithRetry(systemPrompt + RESPONSE_REPAIR_PROMPT, text);
                try {
                    return parseIssues(repairedResponse, rules, text);
                } catch (Exception repairedParseException) {
                    repairedParseException.addSuppressed(firstParseException);
                    throw repairedParseException;
                }
            }
        } catch (Exception exception) {
            throw new IllegalStateException("AI 内容审核调用失败，稿件不能自动放行", exception);
        }
    }

    private String callModelWithRetry(String systemPrompt, String userText) throws Exception {
        log.info("发送给AI模型的文本:\n{}", userText);
        int maxAttempts = Math.max(1, properties.getMaxAttempts());
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            long startedAt = System.nanoTime();
            try {
                String response = callModel(systemPrompt, userText);
                log.info(
                    "AI content review completed on attempt {}/{} in {} ms",
                    attempt,
                    maxAttempts,
                    elapsedMillis(startedAt)
                );
                log.info(response);
                return response;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw exception;
            } catch (Exception exception) {
                boolean retryable = isRetryable(exception);
                long elapsedMillis = elapsedMillis(startedAt);
                if (!retryable || attempt >= maxAttempts) {
                    log.warn(
                        "AI content review failed on attempt {}/{} after {} ms; retryable={}, cause={}: {}",
                        attempt,
                        maxAttempts,
                        elapsedMillis,
                        retryable,
                        exception.getClass().getSimpleName(),
                        exception.getMessage()
                    );
                    throw exception;
                }

                long delayMillis = Math.max(0L, properties.getRetryDelayMillis()) * attempt;
                log.warn(
                    "AI content review attempt {}/{} failed after {} ms with {}: {}; retrying in {} ms",
                    attempt,
                    maxAttempts,
                    elapsedMillis,
                    exception.getClass().getSimpleName(),
                    exception.getMessage(),
                    delayMillis
                );
                if (delayMillis > 0) {
                    try {
                        Thread.sleep(delayMillis);
                    } catch (InterruptedException interruptedException) {
                        Thread.currentThread().interrupt();
                        throw interruptedException;
                    }
                }
            }
        }
        throw new IllegalStateException("AI 内容审核重试流程异常结束");
    }

    private void validateConfiguration() {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("AI 内容审核未启用");
        }
        if (!StringUtils.hasText(properties.getBaseUrl())
            || !StringUtils.hasText(properties.getApiKey())
            || !StringUtils.hasText(properties.getModel())) {
            throw new IllegalStateException("AI 内容审核配置不完整");
        }
    }

    private String callModel(String systemPrompt, String userText) throws Exception {
        Map<String, Object> payload = new HashMap<>();
        payload.put("model", properties.getModel());
        payload.put("temperature", properties.getTemperature());
        payload.put("max_tokens", properties.getMaxTokens());
        payload.put("enable_thinking", properties.isEnableThinking());
        payload.put("response_format", Map.of("type", "json_object"));
        payload.put("messages", List.of(
            Map.of("role", "system", "content", systemPrompt),
            Map.of("role", "user", "content", userText)
        ));

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(normalizeBaseUrl(properties.getBaseUrl()) + CHAT_COMPLETIONS_PATH))
            .timeout(Duration.ofSeconds(Math.max(1, properties.getTimeoutSeconds())))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + properties.getApiKey().trim())
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
            .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 408 || response.statusCode() == 429 || response.statusCode() >= 500) {
            throw new RetryableAiException("SiliconFlow returned HTTP " + response.statusCode());
        }
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("SiliconFlow returned HTTP " + response.statusCode());
        }
        JsonNode root = objectMapper.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText("");
        if (!StringUtils.hasText(content)) {
            throw new IllegalStateException("AI 内容审核返回为空");
        }
        return content;
    }

    private boolean isRetryable(Exception exception) {
        return exception instanceof IOException || exception instanceof RetryableAiException;
    }

    private long elapsedMillis(long startedAt) {
        return Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
    }

    private String buildSystemPrompt(List<SensitiveWordVO> rules) {
        StringBuilder builder = new StringBuilder(SYSTEM_PROMPT);
        builder.append("\n管理员启用的全部审核规则：\n");
        for (SensitiveWordVO rule : rules) {
            builder.append("[规则ID=").append(rule.getId()).append("] ").append(rule.getWord());
            if (StringUtils.hasText(rule.getReplacement())) {
                builder.append("；管理员建议：").append(rule.getReplacement());
            }
            builder.append('\n');
        }
        return builder.toString();
    }

    private List<ContentCheckIssueVO> parseIssues(
        String content,
        List<SensitiveWordVO> rules,
        String reviewedText
    ) throws Exception {
        JsonNode root = objectMapper.readTree(extractJson(content));
        JsonNode issues = resolveIssues(root);

        Map<Long, SensitiveWordVO> ruleMap = new LinkedHashMap<>();
        rules.forEach(rule -> ruleMap.put(rule.getId(), rule));
        List<ContentCheckIssueVO> result = new ArrayList<>();
        int invalidIssueCount = 0;
        for (JsonNode issue : issues) {
            JsonNode returnedRuleId = firstPresent(issue, "rule_id", "ruleId", "id");
            String returnedRule = firstText(issue, "rule", "rule_text", "ruleText");
            String returnedText = firstText(issue, "text", "matched_text", "matchedText", "quote", "excerpt");
            Long ruleId = parseRuleId(returnedRuleId);
            SensitiveWordVO matchedRule = resolveRule(ruleId, returnedRule, rules, ruleMap);
            String matchedText = resolveExactMatchedText(reviewedText, returnedText);
            if (matchedRule == null || !StringUtils.hasText(matchedText)) {
                invalidIssueCount++;
                log.warn(
                    "Ignored invalid AI review issue: returnedRuleId={}, ruleResolved={}, returnedTextLength={}, exactTextResolved={}",
                    returnedRuleId.asText(""),
                    matchedRule != null,
                    returnedText.length(),
                    StringUtils.hasText(matchedText)
                );
                continue;
            }
            ruleId = matchedRule.getId();

            String suggestion = firstText(issue, "suggestion", "advice", "recommendation").trim();
            if (!StringUtils.hasText(suggestion)) {
                suggestion = matchedRule.getReplacement();
            }
            ContentCheckIssueVO item = new ContentCheckIssueVO();
            item.setType(CheckType.SENSITIVE_WORD);
            item.setMessage("稿件内容命中审核规则");
            item.setRuleId(ruleId);
            item.setRule(matchedRule.getWord());
            item.setText(matchedText);
            item.setSuggestion(suggestion);
            result.add(item);
        }
        if (issues.size() > 0 && result.isEmpty()) {
            throw new IllegalStateException(
                "AI 内容审核返回的 " + invalidIssueCount + " 条问题均无法映射到真实规则和稿件原文"
            );
        }
        if (invalidIssueCount > 0) {
            log.warn(
                "AI content review accepted {} valid issues and ignored {} invalid issues",
                result.size(),
                invalidIssueCount
            );
        }
        return result;
    }

    private JsonNode resolveIssues(JsonNode root) {
        if (root == null || root.isNull() || root.isMissingNode()) {
            throw new IllegalStateException("AI 内容审核返回空 JSON");
        }
        if (root.isArray()) {
            return root;
        }
        JsonNode directIssues = firstArray(root, "issues", "violations", "results", "matches", "hits", "problems");
        if (directIssues != null) {
            return directIssues;
        }

        for (String wrapper : List.of("data", "result", "review_result", "reviewResult", "output")) {
            JsonNode nested = root.path(wrapper);
            if (nested.isArray()) {
                return nested;
            }
            if (nested.isObject()) {
                JsonNode nestedIssues = firstArray(
                    nested,
                    "issues",
                    "violations",
                    "results",
                    "matches",
                    "hits",
                    "problems"
                );
                if (nestedIssues != null) {
                    return nestedIssues;
                }
                if (looksLikeIssue(nested)) {
                    return singletonArray(nested);
                }
                if (isExplicitPass(nested)) {
                    return objectMapper.createArrayNode();
                }
            }
        }
        if (looksLikeIssue(root)) {
            return singletonArray(root);
        }
        if (isExplicitPass(root)) {
            return objectMapper.createArrayNode();
        }

        List<String> fieldNames = new ArrayList<>();
        root.fieldNames().forEachRemaining(fieldNames::add);
        throw new IllegalStateException("AI 内容审核返回缺少问题数组，顶层字段=" + fieldNames);
    }

    private JsonNode firstArray(JsonNode object, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = object.path(fieldName);
            if (value.isArray()) {
                return value;
            }
        }
        return null;
    }

    private JsonNode firstPresent(JsonNode object, String... fieldNames) {
        for (String fieldName : fieldNames) {
            JsonNode value = object.path(fieldName);
            if (!value.isMissingNode() && !value.isNull()) {
                return value;
            }
        }
        return objectMapper.missingNode();
    }

    private String firstText(JsonNode object, String... fieldNames) {
        JsonNode value = firstPresent(object, fieldNames);
        return value.isValueNode() ? value.asText("") : "";
    }

    private boolean looksLikeIssue(JsonNode object) {
        return StringUtils.hasText(firstText(object, "text", "matched_text", "matchedText", "quote", "excerpt"))
            && (!firstPresent(object, "rule_id", "ruleId", "id").isMissingNode()
                || StringUtils.hasText(firstText(object, "rule", "rule_text", "ruleText")));
    }

    private boolean isExplicitPass(JsonNode object) {
        for (String booleanField : List.of("passed", "pass", "safe")) {
            JsonNode value = object.path(booleanField);
            if (value.isBoolean() && value.asBoolean()) {
                return true;
            }
        }
        String status = firstText(object, "status", "result").trim().toLowerCase();
        return Set.of("pass", "passed", "safe", "approved").contains(status);
    }

    private ArrayNode singletonArray(JsonNode issue) {
        ArrayNode array = objectMapper.createArrayNode();
        array.add(issue);
        return array;
    }

    private Long parseRuleId(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isIntegralNumber() && node.canConvertToLong()) {
            return node.asLong();
        }
        String text = node.asText("").trim();
        if (!text.matches("\\d+")) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private SensitiveWordVO resolveRule(
        Long ruleId,
        String returnedRule,
        List<SensitiveWordVO> rules,
        Map<Long, SensitiveWordVO> ruleMap
    ) {
        SensitiveWordVO byId = ruleMap.get(ruleId);
        if (byId != null) {
            return byId;
        }
        if (!StringUtils.hasText(returnedRule)) {
            return null;
        }
        String normalizedRule = returnedRule.trim();
        return rules.stream()
            .filter(rule -> StringUtils.hasText(rule.getWord()))
            .filter(rule -> rule.getWord().trim().equals(normalizedRule))
            .findFirst()
            .orElse(null);
    }

    private String resolveExactMatchedText(String reviewedText, String returnedText) {
        if (!StringUtils.hasText(reviewedText) || !StringUtils.hasText(returnedText)) {
            return null;
        }
        String candidate = returnedText.trim();
        if (reviewedText.contains(candidate)) {
            return candidate;
        }

        String unwrapped = unwrapPairedQuotes(candidate);
        if (reviewedText.contains(unwrapped)) {
            return unwrapped;
        }
        String whitespaceMatched = findOriginalTextByNormalizedWhitespace(reviewedText, unwrapped);
        if (StringUtils.hasText(whitespaceMatched)) {
            return whitespaceMatched;
        }
        return findOriginalTextByNormalizedFormatting(reviewedText, unwrapped);
    }

    private String unwrapPairedQuotes(String text) {
        if (text.length() < 2) {
            return text;
        }
        char first = text.charAt(0);
        char last = text.charAt(text.length() - 1);
        boolean wrapped = (first == '"' && last == '"')
            || (first == '\'' && last == '\'')
            || (first == '“' && last == '”')
            || (first == '‘' && last == '’')
            || (first == '「' && last == '」');
        return wrapped ? text.substring(1, text.length() - 1).trim() : text;
    }

    private String findOriginalTextByNormalizedWhitespace(String source, String candidate) {
        String normalizedCandidate = candidate.replaceAll("\\s+", " ").trim();
        if (!StringUtils.hasText(normalizedCandidate)) {
            return null;
        }

        StringBuilder normalizedSource = new StringBuilder();
        List<Integer> originalIndexes = new ArrayList<>();
        boolean previousWhitespace = false;
        for (int index = 0; index < source.length(); index++) {
            char character = source.charAt(index);
            if (Character.isWhitespace(character)) {
                if (!previousWhitespace && normalizedSource.length() > 0) {
                    normalizedSource.append(' ');
                    originalIndexes.add(index);
                }
                previousWhitespace = true;
                continue;
            }
            normalizedSource.append(character);
            originalIndexes.add(index);
            previousWhitespace = false;
        }

        int normalizedStart = normalizedSource.indexOf(normalizedCandidate);
        if (normalizedStart < 0) {
            return null;
        }
        int normalizedEnd = normalizedStart + normalizedCandidate.length() - 1;
        int originalStart = originalIndexes.get(normalizedStart);
        int originalEnd = originalIndexes.get(normalizedEnd) + 1;
        return source.substring(originalStart, originalEnd).trim();
    }

    /**
     * 秀米模板常在正文文字周围插入括号、冒号、下划线等占位符。模型偶尔会在返回
     * 命中片段时省略这些排版字符；这里仅在忽略 Unicode 标点后能够完整对应时，
     * 映射回数据库中真实、连续的原文，避免接受概括或改写后的内容。
     */
    private String findOriginalTextByNormalizedFormatting(String source, String candidate) {
        NormalizedText normalizedSource = normalizeForFormattingMatch(source, true);
        NormalizedText normalizedCandidate = normalizeForFormattingMatch(candidate, false);
        if (normalizedCandidate.text().length() < 2) {
            return null;
        }

        int normalizedStart = normalizedSource.text().indexOf(normalizedCandidate.text());
        if (normalizedStart < 0) {
            return null;
        }
        int normalizedEnd = normalizedStart + normalizedCandidate.text().length() - 1;
        int originalStart = normalizedSource.originalIndexes().get(normalizedStart);
        originalStart = includeMatchingLeadingSeparators(source, candidate, originalStart);
        int originalEnd = normalizedSource.originalIndexes().get(normalizedEnd) + 1;
        return source.substring(originalStart, originalEnd).trim();
    }

    private int includeMatchingLeadingSeparators(String source, String candidate, int originalStart) {
        int firstContentIndex = 0;
        while (firstContentIndex < candidate.length() && isFormattingSeparator(candidate.charAt(firstContentIndex))) {
            firstContentIndex++;
        }
        String leadingSeparators = candidate.substring(0, firstContentIndex);
        int expandedStart = originalStart;
        for (int index = leadingSeparators.length() - 1; index >= 0 && expandedStart > 0; index--) {
            if (source.charAt(expandedStart - 1) != leadingSeparators.charAt(index)) {
                break;
            }
            expandedStart--;
        }
        return expandedStart;
    }

    private NormalizedText normalizeForFormattingMatch(String value, boolean keepOriginalIndexes) {
        StringBuilder normalized = new StringBuilder();
        List<Integer> originalIndexes = new ArrayList<>();
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (isFormattingSeparator(character)) {
                continue;
            }
            normalized.append(character);
            if (keepOriginalIndexes) {
                originalIndexes.add(index);
            }
        }
        return new NormalizedText(normalized.toString(), originalIndexes);
    }

    private boolean isFormattingSeparator(char character) {
        if (Character.isWhitespace(character)) {
            return true;
        }
        int type = Character.getType(character);
        return type == Character.CONNECTOR_PUNCTUATION
            || type == Character.DASH_PUNCTUATION
            || type == Character.START_PUNCTUATION
            || type == Character.END_PUNCTUATION
            || type == Character.INITIAL_QUOTE_PUNCTUATION
            || type == Character.FINAL_QUOTE_PUNCTUATION
            || type == Character.OTHER_PUNCTUATION;
    }

    private record NormalizedText(String text, List<Integer> originalIndexes) {
    }

    private String extractJson(String content) {
        String trimmed = content.trim();
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private String normalizeBaseUrl(String baseUrl) {
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        if (trimmed.endsWith("/v1")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3);
        }
        return trimmed;
    }

    private static final class RetryableAiException extends IllegalStateException {

        private RetryableAiException(String message) {
            super(message);
        }
    }
}
