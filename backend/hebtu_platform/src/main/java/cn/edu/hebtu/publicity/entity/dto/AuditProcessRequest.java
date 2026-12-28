package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 后台稿件审核处理请求体。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AuditProcessRequest {

    /**
     * 稿件 ID。
     */
    private Long articleId;

    /**
     * 审核动作：1-通过，2-退回修改，3-驳回。
     */
    private Integer action;

    /**
     * 审核意见。
     */
    private String comment;

    /**
     * 退回目标。0 表示退回投稿人；1~5 表示退回对应审核层级。
     * 仅 action=2 时生效；未传时兼容旧行为，默认退回投稿人。
     */
    private Integer returnLevel;

    /**
     * 审核人修改后的稿件内容。仅 action=1（通过）时允许提交，修改和通过在同一事务完成。
     */
    private AuditArticleEditRequest editedArticle;

    /**
     * 是否通知投稿人和此前参与审核的人员。
     */
    private Boolean notifyRelatedAuditors = Boolean.TRUE;
}
