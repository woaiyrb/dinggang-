package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 操作日志展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class OperationLogVO {

    private Long id;

    private Long userId;

    private String module;

    private String operation;

    private String requestMethod;

    private String requestUri;

    private String ipAddress;

    private Integer status;

    private String errorMessage;

    private LocalDateTime gmtCreate;
}
