package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * Bind, unbind, and status notification from Xiumi.
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class XiumiNotifyRequest {

    private String type;

    private String appId;

    private String partnerUserId;

    private String openId;

    private String msg;
}
