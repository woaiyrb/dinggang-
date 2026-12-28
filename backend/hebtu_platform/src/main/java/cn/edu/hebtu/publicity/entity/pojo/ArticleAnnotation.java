package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * Inline annotation attached to a published article text selection.
 */
@Data
public class ArticleAnnotation {

    private Long id;

    private Long articleId;

    private Long userId;

    private String quoteText;

    private String content;

    private String anchorKey;

    private Integer startOffset;

    private Integer endOffset;

    private Integer status;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
