package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 前台稿件评论返回对象。
 */
@Data
public class ArticleCommentVO {

    private Long id;

    private Long articleId;

    private Long userId;

    private String userName;

    private String avatarUrl;

    private Long parentId;

    private String content;

    private Integer likeCount;

    private LocalDateTime gmtCreate;
}
