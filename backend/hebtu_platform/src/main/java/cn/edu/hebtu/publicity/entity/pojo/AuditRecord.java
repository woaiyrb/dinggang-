package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 稿件审核记录实体，对应表 bus_audit_record。
 */
@Data
public class AuditRecord {

    private Long id;

    private Long articleId;

    private Long auditorId;

    private Integer auditStep;

    private Integer action;

    private Integer fromStatus;

    private Integer toStatus;

    private String comment;

    private String resultJson;

    private LocalDateTime gmtCreate;
}
