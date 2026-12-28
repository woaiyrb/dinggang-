package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论表 bus_comment 的持久化对象。
 *
 * 对应数据库表：bus_comment
 */
@Data
public class Comment {

    private Long id;

    private Long articleId;

    private Long userId;

    private Long parentId;

    private String content;

    private Integer status;

    private Integer likeCount;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
