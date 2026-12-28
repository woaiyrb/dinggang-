package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 平台公告新增或修改请求体。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class PlatformAnnouncementRequest {

    private String title;

    private String content;

    private Boolean submissionEnabled;

    private String submissionRequirements;

    private Integer status;

    private Integer sortNo;
}
