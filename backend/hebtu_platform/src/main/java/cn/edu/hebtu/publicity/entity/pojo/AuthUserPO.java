package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

/**
 * 管理端登录用户查询结果。
 */
@Data
public class AuthUserPO {

    private Long id;

    private String username;

    private String password;

    private String nickname;

    private String avatarUrl;

    private Long roleId;

    private String roleCode;

    private String roleName;

    private Integer roleLevel;

    private String defaultRoute;

    private Integer userStatus;

    private Integer roleStatus;

    private Long teamId;

    private String teamName;

    private Long regionId;

    private String openid;

    private String oaOpenid;

    private String unionid;
}
