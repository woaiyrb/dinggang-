package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 后台待审核稿件返回对象。
 */
@Data
public class AuditArticleVO {

    private Long id;

    private Long authorId;

    private String authorName;

    private Long teamId;

    private String teamName;

    private Long categoryId;

    private String categoryCode;

    private String categoryName;

    private String title;

    private String summary;

    private String content;

    private Integer type;

    private String videoUrl;

    private String coverUrl;

    private String externalUrl;

    private Integer status;

    private String statusText;

    private Integer viewCount;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Integer shareCount;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
