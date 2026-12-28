package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Builder;
import lombok.Data;
import java.util.List;

/**
 * 登录响应中的用户信息。
 */
@Data
@Builder
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class LoginUserVO {

    private Long id;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String roleCode;

    private String roleName;

    private Long teamId;

    private String teamName;

    private String defaultRoute;

    private Boolean wechatBound;

    private String notificationChannel;
}
