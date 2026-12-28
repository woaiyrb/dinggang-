package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 中心网站已发布文章展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CenterSiteArticleVO {

    private Long id;

    private Long articleId;

    private Long sectionId;

    private String title;

    private String summary;

    private String content;

    private String coverUrl;

    private String authorName;

    private String teamName;

    private String categoryName;

    private String publishUrl;

    private Integer status;

    private Long publisherId;

    private String publisherName;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
