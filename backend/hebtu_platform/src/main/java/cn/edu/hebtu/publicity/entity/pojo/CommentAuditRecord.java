package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论审核记录表 bus_comment_audit_record 的持久化对象。
 *
 * 对应数据库表：bus_comment_audit_record
 */
@Data
public class CommentAuditRecord {

    private Long id;

    private Long commentId;

    private Long auditorId;

    private Integer fromStatus;

    private Integer toStatus;

    private String auditComment;

    private LocalDateTime gmtCreate;
}
