package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class MiniWechatLoginVO {

    private Boolean bindRequired;

    private String token;

    private String tokenType;

    private Long expiresIn;

    private LoginUserVO user;

    public static MiniWechatLoginVO requireBind() {
        return MiniWechatLoginVO.builder()
            .bindRequired(true)
            .build();
    }

    public static MiniWechatLoginVO fromLoginResponse(LoginResponseVO response) {
        return MiniWechatLoginVO.builder()
            .bindRequired(false)
            .token(response.getToken())
            .tokenType(response.getTokenType())
            .expiresIn(response.getExpiresIn())
            .user(response.getUser())
            .build();
    }
}
