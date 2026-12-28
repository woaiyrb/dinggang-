package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 分队新增或修改请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class TeamRequest {

    private String teamName;

    private Long regionId;

    private String region;

    private String schoolName;

    private String bannerUrl;

    private String coverUrl;

    private String intro;

    private Long instructorId;

    private Integer status;
}
