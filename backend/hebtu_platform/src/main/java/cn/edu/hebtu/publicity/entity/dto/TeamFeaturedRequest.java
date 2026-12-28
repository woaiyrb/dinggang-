package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 设置优秀团队请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class TeamFeaturedRequest {

    private Integer status;

    private String featuredImageUrl;
}
