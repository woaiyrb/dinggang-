package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * Request body for creating an inline article annotation.
 */
@Data
public class ArticleAnnotationCreateRequest {

    @JsonProperty("quote_text")
    private String quoteText;

    private String content;

    @JsonProperty("anchor_key")
    private String anchorKey;

    @JsonProperty("start_offset")
    private Integer startOffset;

    @JsonProperty("end_offset")
    private Integer endOffset;
}
