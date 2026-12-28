package cn.edu.hebtu.publicity.entity.constant;

/**
 * 请求用户身份属性名，供认证过滤器与 MVC 拦截器之间传递信息。
 */
public final class UserContextAttributes {

    public static final String CURRENT_USER_ID = "currentUserId";

    public static final String CURRENT_USERNAME = "currentUsername";

    public static final String CURRENT_ROLE_CODE = "currentRoleCode";

    public static final String CURRENT_TEAM_ID = "currentTeamId";

    public static final String CURRENT_REGION_ID = "currentRegionId";

    private UserContextAttributes() {
    }
}
