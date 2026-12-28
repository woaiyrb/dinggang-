package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 投稿稿件，复用 bus_article 表。
 */
@Data
public class Article {

    private Long id;

    private Long authorId;

    private Long teamId;

    private Long categoryId;

    private String title;

    private String summary;

    private String content;

    private Integer type;

    private String videoUrl;

    private String coverUrl;

    private String externalUrl;

    private Integer videoDurationSeconds;

    private Integer status;

    private Integer viewCount;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Integer shareCount;

    private Boolean isPinned;

    private LocalDateTime submittedTime;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
