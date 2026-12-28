package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class AuditPermissionServiceImplTest {
    private final AuditPermissionMapper audits = mock(AuditPermissionMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final RoleMapper roles = mock(RoleMapper.class);
    private final AuthMapper authUsers = mock(AuthMapper.class);
    private final AuditPermissionServiceImpl service = new AuditPermissionServiceImpl(audits,
        new PermissionServiceImpl(authUsers, new AuthProperties(), mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class)), users, mock(TeamMapper.class), roles);

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void ordinaryUserMayReadOwnPermissionsButCannotConfigureOrListOthers() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").build());
        AuthUserPO account = new AuthUserPO();
        account.setId(7L);
        account.setRoleCode("STUDENT");
        account.setUserStatus(1);
        account.setRoleStatus(1);
        when(authUsers.selectAuthUserById(7L)).thenReturn(account);
        service.getPermissionsByUserId(7L);
        verify(audits).selectListByUserId(7L);
        assertCode(403, () -> service.getPermissionsByUserId(null));
        assertCode(403, () -> service.getPermissionsByUserId(8L));
        assertCode(403, () -> service.pagePermissions(1, 10, null, null));
        assertCode(403, () -> service.addPermission(AuditPermission.builder().userId(7L).auditLevel(1).build()));
        assertCode(403, () -> service.deletePermission(1L));
        verify(audits, never()).insert(any());
        verify(audits, never()).deleteById(anyLong());
    }

    @Test
    void adminCannotAssignAutomaticLevelZeroOrInvalidLevels() {
        admin();
        for (int level : new int[] {0, -1, 6, 10}) {
            assertCode(400, () -> service.addPermission(AuditPermission.builder().userId(7L).auditLevel(level).build()));
        }
        verify(audits, never()).insert(any());
    }

    @Test
    void adminMayAssignManualLevelAfterLockingActiveTargetAccount() {
        admin();
        SysUser user = new SysUser();
        user.setId(7L);
        user.setStatus(1);
        when(users.selectByIdForUpdate(7L)).thenReturn(user);
        when(audits.insert(any())).thenReturn(1);
        assertTrue(service.addPermission(AuditPermission.builder().userId(7L).auditLevel(3).build()));
        var order = inOrder(users, audits);
        order.verify(users).selectByIdForUpdate(7L);
        order.verify(audits).insert(any());
    }

    @Test
    void formerAdminCannotRestorePrivilegesUsingOldToken() {
        admin();
        AuthUserPO current = authUsers.selectAuthUserById(1L);
        current.setRoleCode("STUDENT");
        assertCode(403, () -> service.addPermission(AuditPermission.builder().userId(1L).auditLevel(5).build()));
        assertCode(403, () -> service.deletePermission(1L));
        verifyNoInteractions(audits, users);
    }

    private void admin() {
        UserContext.set(CurrentUser.builder().userId(1L).roleCode("ADMIN").build());
        AuthUserPO user = new AuthUserPO();
        user.setId(1L);
        user.setRoleCode("ADMIN");
        user.setUserStatus(1);
        user.setRoleStatus(1);
        when(authUsers.selectAuthUserById(1L)).thenReturn(user);
        when(roles.selectActiveSystemAdminIdForUpdate(1L)).thenReturn(1L);
    }

    private void assertCode(int code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code, assertThrows(BusinessException.class, action).getCode());
    }
}
