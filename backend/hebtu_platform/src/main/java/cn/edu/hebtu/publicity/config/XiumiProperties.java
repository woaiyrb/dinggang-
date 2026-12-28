package cn.edu.hebtu.publicity.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Xiumi enterprise sync settings.
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.xiumi")
public class XiumiProperties {

    /**
     * App id assigned by Xiumi after review.
     */
    private String appId;

    /**
     * Shared secret used by Xiumi in the Authorization header.
     */
    private String secret;

    /**
     * Optional bind page url provided by Xiumi.
     */
    private String bindUrl;

    /**
     * Optional editor page url provided by Xiumi.
     */
    private String editorUrl;

    /**
     * Public image base url returned to Xiumi after image upload.
     */
    private String assetBaseUrl = "/uploads/xiumi";

    /**
     * Local directory used to store images uploaded by Xiumi.
     */
    private String uploadDir = "uploads/xiumi";
}
