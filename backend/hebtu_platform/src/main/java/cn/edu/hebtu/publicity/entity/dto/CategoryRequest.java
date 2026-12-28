package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 分类新增或修改请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class CategoryRequest {

    private String categoryName;

    private String description;

    private String writingTip;

    private Integer sortNo;

    private Integer status;
}
