package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PdfAccessPolicyTest {
    private final AuthMapper accounts = mock(AuthMapper.class);
    private final TeamMapper teams = mock(TeamMapper.class);
    private final AuthUserPO actor = new AuthUserPO();
    private final PdfAccessPolicy policy = new PdfAccessPolicy(accounts, teams, mock(AuditPermissionMapper.class), new AuthProperties());

    @BeforeEach void setup() {
        actor.setId(7L);
        actor.setRoleCode("STUDENT");
        actor.setUserStatus(1);
        actor.setRoleStatus(1);
        actor.setTeamId(3L);
        when(accounts.selectAuthUserById(7L)).thenReturn(actor);
        UserContext.set(CurrentUser.builder().userId(7L).build());
    }

    @AfterEach void cleanup() { UserContext.clear(); }

    @Test void unpublishedFilesAreLimitedToOwnerOrAuthorizedStaff() {
        policy.requireRead(0, 7L, 3L);
        assertEquals(403, assertThrows(BusinessException.class, () -> policy.requireRead(0, 8L, 3L)).getCode());
        assertFalse(policy.canManage(actor, 8L));
    }

    @Test void assignedTeacherCanReadButCannotManageAnotherUpload() {
        actor.setRoleCode("TEACHER");
        SysTeam team = new SysTeam();
        team.setId(3L);
        team.setStatus(1);
        team.setInstructorId(7L);
        when(teams.selectById(3L)).thenReturn(team);
        policy.requireRead(0, 8L, 3L);
        assertEquals(403, assertThrows(BusinessException.class, () -> policy.requireManage(actor, 8L)).getCode());
    }

    @Test void publishedFilesRemainPublicButDraftsRequireLogin() {
        UserContext.clear();
        policy.requireRead(1, 8L, 3L);
        assertEquals(401, assertThrows(BusinessException.class, () -> policy.requireRead(0, 8L, 3L)).getCode());
    }
}
