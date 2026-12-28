package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 后台稿件审核记录返回对象。
 */
@Data
public class AuditRecordVO {

    private Long id;

    private Long articleId;

    private String articleTitle;

    private Long auditorId;

    private String auditorName;

    private Integer auditStep;

    private Integer stageCode;

    private String stageName;

    private Integer action;

    private String actionText;

    private Integer fromStatus;

    private String fromStatusText;

    private Integer toStatus;

    private String toStatusText;

    private String comment;

    @JsonIgnore
    private String resultJson;

    private ContentCheckResult aiReviewResult;

    private LocalDateTime gmtCreate;
}
