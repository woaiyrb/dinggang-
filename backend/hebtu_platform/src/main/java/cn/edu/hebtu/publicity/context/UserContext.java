package cn.edu.hebtu.publicity.context;

import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import java.util.Optional;

/**
 * 当前请求用户上下文，基于 ThreadLocal 隔离不同请求。
 */
public final class UserContext {

    private static final ThreadLocal<CurrentUser> CURRENT_USER = new ThreadLocal<>();

    private UserContext() {
    }

    public static void set(CurrentUser currentUser) {
        if (currentUser == null || !currentUser.hasIdentity()) {
            clear();
            return;
        }
        CURRENT_USER.set(currentUser);
    }

    public static Optional<CurrentUser> getCurrentUser() {
        return Optional.ofNullable(CURRENT_USER.get());
    }

    public static CurrentUser requireCurrentUser() {
        return getCurrentUser()
            .orElseThrow(() -> new BusinessException(ResultCode.UNAUTHORIZED));
    }

    public static Optional<Long> getCurrentUserId() {
        return getCurrentUser().map(CurrentUser::getUserId);
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
