package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AttachmentMapper;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.RegionMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IFileUploadService;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

class TeamAvatarPermissionTest {
    private final TeamMapper teams = mock(TeamMapper.class);
    private final AttachmentMapper attachments = mock(AttachmentMapper.class);
    private final AuthMapper auth = mock(AuthMapper.class);
    private final AuditPermissionMapper auditPermissions = mock(AuditPermissionMapper.class);
    private final IFileUploadService uploads = mock(IFileUploadService.class);
    private TeamServiceImpl service;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.setEnabled(true);
        service = new TeamServiceImpl(teams, mock(RegionMapper.class), mock(UserMapper.class),
            attachments, auth, uploads, new PermissionServiceImpl(auth, properties, mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class)), properties, auditPermissions);
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").teamId(3L).build());
        when(auth.selectAuthUserById(7L)).thenAnswer(call -> {
            CurrentUser current = UserContext.requireCurrentUser();
            AuthUserPO account = new AuthUserPO();
            account.setId(7L);
            account.setRoleCode(current.getRoleCode());
            account.setTeamId(current.getTeamId());
            account.setUserStatus(1);
            account.setRoleStatus(1);
            return account;
        });
        when(teams.selectVoById(3L)).thenReturn(team(3L));
        when(auditPermissions.selectListByUserId(7L)).thenReturn(List.of(permission(1, 3L)));
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER", "ADMIN", "SYSTEM_ADMIN"})
    void ownTeamPropagandistUsesTheExistingUploadRoleAndScopeRules(String roleCode) {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode(roleCode).teamId(3L).build());
        assertTrue(service.canManageMyTeamAvatar());
        assertTrue(service.canManageTeamAvatar(3L));
        verifyNoInteractions(uploads, attachments);
        assertAvatarUploadAllowed(3L);
    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "TEACHER", "ADMIN", "SYSTEM_ADMIN"})
    void roleAloneDoesNotReplaceTeamPropagandistPermission(String roleCode) {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode(roleCode).teamId(3L).build());
        when(auditPermissions.selectListByUserId(7L)).thenReturn(List.of());
        assertOwnAvatarDenied();
    }

    @Test
    void anotherTeamsLevelOnePermissionDoesNotAllowOwnTeamAvatar() {
        when(auditPermissions.selectListByUserId(7L)).thenReturn(List.of(permission(1, 4L)));
        assertOwnAvatarDenied();
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5})
    void higherAuditLevelDoesNotReplaceLevelOnePermission(int auditLevel) {
        when(auditPermissions.selectListByUserId(7L)).thenReturn(List.of(permission(auditLevel, 3L)));
        assertOwnAvatarDenied();
    }

    @Test
    void globalLevelOnePermissionStillRequiresVisibleTeam() {
        when(auditPermissions.selectListByUserId(7L)).thenReturn(List.of(permission(1, null)));
        when(teams.selectVoById(4L)).thenReturn(team(4L));
        assertTrue(service.canManageMyTeamAvatar());
        assertTrue(service.canManageTeamAvatar(3L));
        assertFalse(service.canManageTeamAvatar(4L));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(4L, null)).getCode());
        verifyNoInteractions(uploads, attachments);
        assertAvatarUploadAllowed(3L);
    }

    @Test
    void disabledAccountCannotReuseItsLevelOnePermission() {
        AuthUserPO account = account(3L);
        account.setUserStatus(0);
        when(auth.selectAuthUserById(7L)).thenReturn(account);
        assertOwnAvatarDenied();
    }

    @Test
    void disabledRoleCannotReuseItsLevelOnePermission() {
        AuthUserPO account = account(3L);
        account.setRoleStatus(0);
        when(auth.selectAuthUserById(7L)).thenReturn(account);
        assertOwnAvatarDenied();
    }

    @Test
    void unboundUserHasNoAvatarPermission() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").build());
        assertFalse(service.canManageMyTeamAvatar());
        verifyNoInteractions(teams, uploads, attachments);
    }

    @Test
    void missingTeamHasNoAvatarPermission() {
        when(teams.selectVoById(3L)).thenReturn(null);
        assertFalse(service.canManageMyTeamAvatar());
        assertFalse(service.canManageTeamAvatar(3L));
        assertEquals(404, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(3L, null)).getCode());
        verifyNoInteractions(uploads, attachments);
    }

    @Test
    void unsupportedRoleIsDeniedByBothQueryAndUpload() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("VISITOR").teamId(3L).build());
        assertFalse(service.canManageMyTeamAvatar());
        assertFalse(service.canManageTeamAvatar(3L));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(3L, null)).getCode());
        verifyNoInteractions(uploads, attachments);
    }

    @Test
    void permissionForOwnTeamDoesNotAllowUploadingToAnotherTeam() {
        when(teams.selectVoById(4L)).thenReturn(team(4L));
        assertTrue(service.canManageMyTeamAvatar());
        assertTrue(service.canManageTeamAvatar(3L));
        assertFalse(service.canManageTeamAvatar(4L));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(4L, null)).getCode());
        verifyNoInteractions(uploads, attachments);
    }

    @Test
    void missingLoginStillReturnsUnauthorized() {
        UserContext.clear();
        assertEquals(401, assertThrows(BusinessException.class, service::canManageMyTeamAvatar).getCode());
        assertEquals(401, assertThrows(BusinessException.class, () -> service.canManageTeamAvatar(3L)).getCode());
        assertEquals(401, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(3L, null)).getCode());
    }

    @Test
    void oldTeamClaimCannotAccessTheFormerTeamAfterReassignment() {
        AuthUserPO moved = new AuthUserPO();
        moved.setId(7L);
        moved.setRoleCode("STUDENT");
        moved.setTeamId(4L);
        moved.setUserStatus(1);
        moved.setRoleStatus(1);
        when(auth.selectAuthUserById(7L)).thenReturn(moved);
        when(teams.selectVoById(4L)).thenReturn(team(4L));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.getTeam(3L)).getCode());
        assertEquals(4L, service.getTeam(4L).getId());
        assertFalse(service.canManageMyTeamAvatar());
        assertFalse(service.canManageTeamAvatar(3L));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(3L, null)).getCode());
        verifyNoInteractions(uploads, attachments);
    }

    @Test
    void databaseAndUnexpectedBusinessErrorsAreNotHiddenAsFalse() {
        IllegalStateException databaseError = new IllegalStateException("database unavailable");
        BusinessException serviceError = new BusinessException(ResultCode.INTERNAL_ERROR);
        when(teams.selectVoById(3L)).thenThrow(databaseError, serviceError);
        assertSame(databaseError, assertThrows(IllegalStateException.class, service::canManageMyTeamAvatar));
        assertSame(serviceError, assertThrows(BusinessException.class, service::canManageMyTeamAvatar));
    }

    private TeamVO team(Long id) {
        TeamVO team = new TeamVO();
        team.setId(id);
        team.setStatus(1);
        return team;
    }

    private AuditPermission permission(int auditLevel, Long teamId) {
        AuditPermission permission = new AuditPermission();
        permission.setUserId(7L);
        permission.setAuditLevel(auditLevel);
        permission.setTargetTeamId(teamId);
        return permission;
    }

    private AuthUserPO account(Long teamId) {
        AuthUserPO account = new AuthUserPO();
        account.setId(7L);
        account.setRoleCode("STUDENT");
        account.setTeamId(teamId);
        account.setUserStatus(1);
        account.setRoleStatus(1);
        return account;
    }

    private void assertOwnAvatarDenied() {
        assertFalse(service.canManageMyTeamAvatar());
        assertFalse(service.canManageTeamAvatar(3L));
        assertEquals(403, assertThrows(BusinessException.class, () -> service.uploadTeamAvatar(3L, null)).getCode());
        verifyNoInteractions(uploads, attachments);
    }

    private void assertAvatarUploadAllowed(Long teamId) {
        var file = new MockMultipartFile("file", "avatar.png", "image/png", new byte[] {1});
        var uploaded = new FileUploadResponseVO("/uploads/team_avatar/avatar.png", "avatar.png", "image/png", 1L);
        when(uploads.upload(file, "team_avatar")).thenReturn(uploaded);
        when(teams.updateAvatar(teamId, uploaded.getUrl())).thenReturn(1);
        assertSame(uploaded, service.uploadTeamAvatar(teamId, file));
        verify(uploads).upload(file, "team_avatar");
        verify(attachments).bindBizByUrl(uploaded.getUrl(), "team_avatar", teamId);
        verify(teams).updateAvatar(teamId, uploaded.getUrl());
    }
}
