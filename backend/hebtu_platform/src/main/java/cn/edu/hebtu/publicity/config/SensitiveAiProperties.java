package cn.edu.hebtu.publicity.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI semantic moderation settings for sensitive word rules.
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.sensitive-ai")
public class SensitiveAiProperties {

    /**
     * Master switch for semantic detection.
     */
    private boolean enabled = true;

    /**
     * SiliconFlow base url, for example https://api.siliconflow.cn.
     */
    private String baseUrl;

    /**
     * SiliconFlow API key.
     */
    private String apiKey;

    /**
     * Chat model name. Keep configurable so it can be replaced without code changes.
     */
    private String model = "Qwen/Qwen3-8B";

    /**
     * 单次模型调用超时。命中规则时响应内容更长，给模型保留足够生成时间。
     */
    private int timeoutSeconds = 90;

    /**
     * 包含首次调用在内的最大尝试次数。
     */
    private int maxAttempts = 2;

    /**
     * 可重试故障发生后的基础等待时间。
     */
    private long retryDelayMillis = 2000L;

    private double temperature = 0.1;

    private int maxTokens = 2048;

    /**
     * 内容审核只需要结构化结论，默认关闭 Qwen3 思考模式以减少延迟和格式漂移。
     */
    private boolean enableThinking = false;

}
