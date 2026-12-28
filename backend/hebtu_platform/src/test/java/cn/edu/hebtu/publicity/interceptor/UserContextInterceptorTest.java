package cn.edu.hebtu.publicity.interceptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.RevokedSessionMapper;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.security.SessionSecurityService;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.config.JwtProperties;
import cn.edu.hebtu.publicity.entity.constant.UserContextAttributes;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.utils.JwtUtil;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class UserContextInterceptorTest {

    private final AuthMapper accounts = mock(AuthMapper.class);
    private final SessionSecurityService sessions = new SessionSecurityService(accounts, jwtProperties(), mock(RevokedSessionMapper.class));
    private final UserContextInterceptor userContextInterceptor = new UserContextInterceptor(
        authProperties(true), sessions
    );

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void preHandleShouldSetCurrentUserFromBearerToken() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/user/profile");
        AuthUserPO account = new AuthUserPO();
        account.setId(12L);
        account.setUsername("student");
        account.setPassword("test-only-password-snapshot");
        account.setRoleCode("INTERN");
        account.setUserStatus(1);
        account.setRoleStatus(1);
        account.setTeamId(3L);
        account.setRegionId(2L);
        when(accounts.selectAuthUserById(12L)).thenReturn(account);
        String token = sessions.issueToken(account, Duration.ofHours(1));
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        boolean result = userContextInterceptor.preHandle(
            request,
            new MockHttpServletResponse(),
            new Object()
        );

        assertThat(result).isTrue();
        assertThat(UserContext.getCurrentUser()).isPresent();
        CurrentUser currentUser = UserContext.getCurrentUser().orElseThrow();
        assertThat(currentUser.getUserId()).isEqualTo(12L);
        assertThat(currentUser.getUsername()).isEqualTo("student");
        assertThat(currentUser.getRoleCode()).isEqualTo("INTERN");
        assertThat(currentUser.getTeamId()).isEqualTo(3L);
        assertThat(currentUser.getRegionId()).isEqualTo(2L);
        assertThat(currentUser.getToken()).isEqualTo(token);
    }

    @Test
    void preHandleShouldRejectInvalidAuthorizationHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/user/profile");
        request.addHeader(HttpHeaders.AUTHORIZATION, "test-token");

        assertThatThrownBy(() -> userContextInterceptor.preHandle(
            request,
            new MockHttpServletResponse(),
            new Object()
        ))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(ResultCode.UNAUTHORIZED.getCode());
    }

    @Test
    void preHandleShouldSetDefaultUserWhenAuthDisabled() {
        UserContextInterceptor disabledAuthInterceptor = new UserContextInterceptor(
            authProperties(false), sessions
        );
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/user/profile");

        boolean result = disabledAuthInterceptor.preHandle(
            request,
            new MockHttpServletResponse(),
            new Object()
        );

        assertThat(result).isTrue();
        CurrentUser currentUser = UserContext.getCurrentUser().orElseThrow();
        assertThat(currentUser.getUserId()).isEqualTo(1L);
        assertThat(currentUser.getUsername()).isEqualTo("admin");
        assertThat(currentUser.getRoleCode()).isEqualTo("SYSTEM_ADMIN");
        assertThat(currentUser.getTeamId()).isNull();
        assertThat(currentUser.getRegionId()).isNull();
    }

    @Test
    void afterCompletionShouldClearCurrentUser() {
        UserContext.set(CurrentUser.builder().userId(1L).build());

        userContextInterceptor.afterCompletion(
            new MockHttpServletRequest(),
            new MockHttpServletResponse(),
            new Object(),
            null
        );

        assertThat(UserContext.getCurrentUser()).isEmpty();
    }

    private static JwtProperties jwtProperties() {
        JwtProperties jwtProperties = new JwtProperties();
        jwtProperties.setSecret("hebtu-publicity-platform-jwt-secret-32-bytes");
        jwtProperties.setExpiresIn(7200L);
        return jwtProperties;
    }

    private static AuthProperties authProperties(boolean enabled) {
        AuthProperties authProperties = new AuthProperties();
        authProperties.setEnabled(enabled);
        return authProperties;
    }
}
