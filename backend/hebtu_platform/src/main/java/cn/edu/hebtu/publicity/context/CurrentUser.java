package cn.edu.hebtu.publicity.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 当前请求中的用户身份信息。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CurrentUser {

    private Long userId;

    private String username;

    private String roleCode;

    private Long teamId;

    private Long regionId;

    private String token;

    public boolean hasIdentity() {
        return userId != null
            || username != null
            || roleCode != null
            || teamId != null
            || regionId != null
            || token != null;
    }
}
