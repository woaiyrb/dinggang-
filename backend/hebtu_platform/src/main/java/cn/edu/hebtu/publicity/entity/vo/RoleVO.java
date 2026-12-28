package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 角色展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class RoleVO {

    private Long id;

    private String roleCode;

    private String roleName;

    private Integer roleLevel;

    private String description;

    private String defaultRoute;

    private Integer sortOrder;

    private Integer status;
}
