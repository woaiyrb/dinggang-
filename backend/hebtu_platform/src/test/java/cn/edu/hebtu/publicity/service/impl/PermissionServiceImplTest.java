package cn.edu.hebtu.publicity.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.enums.DataScope;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * 权限联调开关测试。
 */
class PermissionServiceImplTest {

    private final AuthMapper users = mock(AuthMapper.class);
    private final PermissionServiceImpl service = new PermissionServiceImpl(users, new AuthProperties(), mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class));

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "SYSTEM_ADMIN", "PROPAGANDA_ADMIN", "DEPARTMENT_ADMIN", "STUDENT_ADMIN"})
    void enabledCurrentAdminRetainsExistingRoleCompatibility(String role) {
        currentAccount(role, 1, 1);
        service.requireAdmin();
        if (role.equals("ADMIN") || role.equals("SYSTEM_ADMIN")) {
            service.requirePermission("role:update");
        } else {
            forbidden(() -> service.requirePermission("role:update"));
        }
        service.requireAnyRole("TEACHER");
    }

    @Test
    void oldAdminTokenCannotBypassAnyRoleOrPermissionGuardAfterDemotion() {
        currentAccount("STUDENT", 1, 1);
        forbidden(service::requireAdmin);
        forbidden(() -> service.requireAnyRole("TEACHER"));
        forbidden(() -> service.requirePermission("role:update"));
    }

    @Test
    void disabledAccountOrRoleCannotUseOldAdminToken() {
        currentAccount("ADMIN", 0, 1);
        forbidden(service::requireAdmin);
        currentAccount("ADMIN", 1, 0);
        forbidden(service::requireAdmin);
        when(users.selectAuthUserById(7L)).thenReturn(null);
        forbidden(service::requireAdmin);
    }

    @Test
    void dataScopeUsesCurrentRoleAndTeamInsteadOfTokenClaims() {
        AuthUserPO account = currentAccount("TEACHER", 1, 1);
        account.setTeamId(9L);
        CurrentUser stale = UserContext.requireCurrentUser();
        assertEquals(DataScope.TEAM, service.resolveDataScope(stale));
        assertEquals(9L, service.resolveScopeTeamId(stale));
        account.setRoleCode("STUDENT");
        assertEquals(DataScope.SELF, service.resolveDataScope(stale));
    }

    private AuthUserPO currentAccount(String role, int accountStatus, int roleStatus) {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("ADMIN").teamId(3L).build());
        AuthUserPO account = new AuthUserPO();
        account.setId(7L);
        account.setRoleCode(role);
        account.setUserStatus(accountStatus);
        account.setRoleStatus(roleStatus);
        when(users.selectAuthUserById(7L)).thenReturn(account);
        return account;
    }

    private void forbidden(org.junit.jupiter.api.function.Executable operation) {
        assertEquals(403, assertThrows(BusinessException.class, operation).getCode());
    }

    @Test
    void disabledAuthenticationMustNotBypassManagementGuards() {
        AuthProperties authProperties = new AuthProperties();
        authProperties.setEnabled(false);
        PermissionServiceImpl permissionService = new PermissionServiceImpl(
            mock(AuthMapper.class),
            authProperties
        , mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class));
        forbidden(permissionService::requireAdmin);
        forbidden(() -> permissionService.requirePermission("role:update"));
        forbidden(() -> permissionService.resolveDataScope(null));
        forbidden(() -> permissionService.resolveScopeTeamId(null));
        forbidden(() -> permissionService.resolveScopeRegionId(null));
    }
}
