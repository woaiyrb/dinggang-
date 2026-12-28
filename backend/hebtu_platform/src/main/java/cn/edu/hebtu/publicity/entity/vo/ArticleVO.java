package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 稿件展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ArticleVO {

    private Long id;

    private Long authorId;

    private String authorName;

    private String avatarUrl;

    private String roleCode;

    private String roleName;

    private Long teamId;

    private String teamName;

    private Long categoryId;

    private String categoryName;

    private String writingTip;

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

    private Boolean liked;

    private Boolean favorited;

    private LocalDateTime submittedTime;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;

    private List<ArticleAssetVO> assets;
}
