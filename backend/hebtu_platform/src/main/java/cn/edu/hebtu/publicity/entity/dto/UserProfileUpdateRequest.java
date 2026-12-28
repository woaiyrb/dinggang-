package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Getter;

/**
 * 用户端个人资料修改请求。
 */
@Getter
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserProfileUpdateRequest {

    private String avatarUrl;

    private String phone;

    @JsonIgnore
    private boolean avatarUrlPresent;

    @JsonIgnore
    private boolean phonePresent;

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
        this.avatarUrlPresent = true;
    }

    public void setPhone(String phone) {
        this.phone = phone;
        this.phonePresent = true;
    }
}
