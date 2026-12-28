package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 后台评论审核接口的请求体。
 *
 * 不直接对应数据库表，用于接收 PATCH /admin/comments/{comment_id}/audit 的 JSON Body。
 */
@Data
public class CommentAuditRequest {

    private Integer status;

    @JsonProperty("audit_comment")
    private String auditComment;
}
