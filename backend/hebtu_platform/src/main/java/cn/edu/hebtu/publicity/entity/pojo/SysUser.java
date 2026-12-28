package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 用户表实体。
 */
@Data
public class SysUser {

    private Long id;

    private String username;

    private String password;

    private String nickname;

    private String avatarUrl;

    private String phone;

    private String openid;

    private String unionid;

    private String oaOpenid;

    private Long roleId;

    private Long teamId;

    private Long regionId;

    private Integer status;

    private LocalDateTime lastLoginTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
