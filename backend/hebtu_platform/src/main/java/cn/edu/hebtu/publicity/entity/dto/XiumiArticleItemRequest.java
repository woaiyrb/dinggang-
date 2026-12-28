package cn.edu.hebtu.publicity.entity.dto;

import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * Article item pushed by Xiumi.
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class XiumiArticleItemRequest {

    private Long articleId;

    private String title;

    private String summary;

    private String description;

    private String picurl;
}
