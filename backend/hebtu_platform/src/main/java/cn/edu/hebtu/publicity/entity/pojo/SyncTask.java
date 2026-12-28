package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 外部同步任务实体，对应表 sys_sync_task。
 */
@Data
public class SyncTask {

    private Long id;

    private String bizType;

    private Long bizId;

    private String targetPlatform;

    private Integer status;

    private Integer retryCount;

    private String errorMessage;

    private Long operatorId;

    private String requestPayload;

    private String responseBody;

    private String externalId;

    private LocalDateTime lastRetryTime;

    private LocalDateTime finishedTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
