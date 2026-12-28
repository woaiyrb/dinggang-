package cn.edu.hebtu.publicity.entity;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditPermission {
    private Long id;
    private Long userId;
    private Integer auditLevel;
    private Long targetTeamId;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;
}
