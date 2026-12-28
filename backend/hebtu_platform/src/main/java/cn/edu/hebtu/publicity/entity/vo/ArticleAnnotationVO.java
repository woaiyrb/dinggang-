package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * Inline article annotation shown on article detail pages.
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ArticleAnnotationVO {

    private Long id;

    private Long articleId;

    private Long userId;

    private String userName;

    private String avatarUrl;

    private String quoteText;

    private String content;

    private String anchorKey;

    private Integer startOffset;

    private Integer endOffset;

    private LocalDateTime gmtCreate;
}
