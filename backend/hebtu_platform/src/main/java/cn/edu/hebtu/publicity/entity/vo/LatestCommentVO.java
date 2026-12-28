package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 用户端最新评论展示对象。
 */
@Data
public class LatestCommentVO {

    private Long id;

    private Long articleId;

    private String articleTitle;

    private Long userId;

    private String userName;

    private String avatarUrl;

    private Long teamId;

    private String teamName;

    private String content;

    private Integer likeCount;

    private LocalDateTime gmtCreate;
}
