package cn.edu.hebtu.publicity.entity.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 后台评论列表返回给前端的展示对象。
 *
 * 不直接对应单张数据库表，由 bus_comment、bus_article、sys_user 联合查询得到。
 */
@Data
public class CommentVO {

    private Long id;

    private Long articleId;

    private String articleTitle;

    private Long userId;

    private String userName;

    private Long parentId;

    private String content;

    private Integer status;

    private String statusText;

    private Integer likeCount;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
