package cn.edu.hebtu.publicity.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * WeChat Official Account publish settings.
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.wechat.official")
public class WechatOfficialProperties {

    private String appId;

    private String appSecret;

    /**
     * Used when an article has no cover image, or uploading the cover to WeChat fails.
     */
    private String defaultThumbMediaId;

    /**
     * Public origin used to resolve relative image URLs before uploading them to WeChat.
     */
    private String publicBaseUrl;

    private int timeoutSeconds = 20;

    /**
     * Template ID for audit result notifications
     */
    private String auditTemplateId;

    /**
     * Template ID for platform announcement notifications
     */
    private String announcementTemplateId;
}
