package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 用户新增或修改请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserRequest {

    private String username;

    private String password;

    private String nickname;

    private String avatarUrl;

    private String phone;

    private Long roleId;

    private Long teamId;

    private Long regionId;

    private Integer status;
}
