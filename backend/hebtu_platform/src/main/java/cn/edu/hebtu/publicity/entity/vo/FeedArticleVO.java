package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 实习动态稿件返回对象。
 */
@Data
public class FeedArticleVO {

    private Long id;

    private Long authorId;

    private String authorName;

    private String avatarUrl;

    private String teamAvatarUrl;

    private Long teamId;

    private String teamName;

    private Long categoryId;

    private String categoryName;

    private String title;

    private String summary;

    private String content;

    private Integer type;

    private String videoUrl;

    private String coverUrl;

    private String externalUrl;

    private Integer status;

    private Integer viewCount;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Integer shareCount;

    private Boolean liked;

    private Boolean favorited;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;

    private LocalDateTime actionTime;
}
