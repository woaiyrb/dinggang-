package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 用户展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String phone;

    private Long roleId;

    private String roleCode;

    private String roleName;

    private Long teamId;

    private String teamName;

    private Long regionId;

    private String regionName;

    private Integer status;

    private LocalDateTime lastLoginTime;

    private List<Long> roleIds;
}
