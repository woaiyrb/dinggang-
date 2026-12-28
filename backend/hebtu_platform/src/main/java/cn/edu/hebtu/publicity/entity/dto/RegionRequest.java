package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 区域新增或修改请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class RegionRequest {

    private String regionCode;

    private String regionName;

    private Integer sortNo;

    private Integer status;
}
