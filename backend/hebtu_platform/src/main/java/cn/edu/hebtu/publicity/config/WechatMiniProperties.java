package cn.edu.hebtu.publicity.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * WeChat mini program login settings.
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.wechat.mini")
public class WechatMiniProperties {

    private String appId;

    private String appSecret;

    private String auditTemplateId;

    private String announcementTemplateId;
}
