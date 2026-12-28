package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 外部同步任务返回对象。
 */
@Data
public class SyncTaskVO {

    private Long id;

    private String bizType;

    private Long bizId;

    private String targetPlatform;

    private Integer status;

    private String statusText;

    private Integer retryCount;

    private String errorMessage;

    private Long operatorId;

    private String operatorName;

    private String requestPayload;

    private String responseBody;

    private String externalId;

    private LocalDateTime lastRetryTime;

    private LocalDateTime finishedTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
