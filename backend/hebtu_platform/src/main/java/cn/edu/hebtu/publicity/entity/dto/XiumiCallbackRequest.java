package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 秀米回调请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class XiumiCallbackRequest {

    private String sessionKey;

    private String xiumiId;

    private String title;

    private String content;

    private String html;

    private String coverUrl;
}
