package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

/**
 * 角色表实体。
 */
@Data
public class SysRole {

    private Long id;

    private String roleCode;

    private String roleName;

    private Integer roleLevel;

    private String description;

    private String defaultRoute;

    private Integer sortOrder;

    private Integer status;
}
