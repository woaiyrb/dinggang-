package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.AnnouncementSubmissionRequest;
import cn.edu.hebtu.publicity.entity.pojo.PlatformAnnouncement;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AnnouncementSubmissionServiceImplTest {
    private final AnnouncementSubmissionMapper submissions = mock(AnnouncementSubmissionMapper.class);
    private final PlatformAnnouncementMapper announcements = mock(PlatformAnnouncementMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final TeamMapper teams = mock(TeamMapper.class);
    private final AuthMapper authUsers = mock(AuthMapper.class);
    private AnnouncementSubmissionServiceImpl service;
    private UserVO student;
    private PlatformAnnouncement announcement;
    private SysTeam team;

    @BeforeEach
    void setUp() {
        AuthProperties auth = new AuthProperties();
        auth.setEnabled(true);
        service = new AnnouncementSubmissionServiceImpl(submissions, announcements, users, teams,
            new PermissionServiceImpl(authUsers, auth, mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class)));
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").teamId(999L).username("stale-name").build());
        student = new UserVO();
        student.setId(7L);
        student.setNickname("真实学生姓名");
        student.setUsername("student007");
        student.setRoleCode("STUDENT");
        student.setStatus(1);
        student.setTeamId(3L);
        when(users.selectUserVoById(7L)).thenReturn(student);
        announcement = new PlatformAnnouncement();
        announcement.setId(11L);
        announcement.setTitle("征稿活动");
        announcement.setStatus(1);
        announcement.setSubmissionEnabled(true);
        when(announcements.selectByIdForUpdate(11L)).thenReturn(announcement);
        team = new SysTeam();
        team.setId(3L);
        team.setTeamName("真实分队");
        team.setStatus(1);
        when(teams.selectById(3L)).thenReturn(team);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void snapshotsIdentityFromDatabaseAndKeepsPlainTextParagraphs() {
        when(submissions.selectByUserAndKeyForUpdate(7L, "key-1")).thenReturn(stored());
        AnnouncementSubmissionVO result = service.submit(11L, request());
        ArgumentCaptor<AnnouncementSubmissionVO> saved = ArgumentCaptor.forClass(AnnouncementSubmissionVO.class);
        verify(submissions).insertIdempotent(saved.capture(), eq("key-1"));
        assertEquals(7L, saved.getValue().getStudentId());
        assertEquals("真实学生姓名", saved.getValue().getStudentName());
        assertEquals(3L, saved.getValue().getTeamId());
        assertEquals("真实分队", saved.getValue().getTeamName());
        assertEquals("征稿活动", saved.getValue().getAnnouncementTitle());
        assertEquals("第一段\n第二段", saved.getValue().getContent());
        assertFalse(saved.getValue().getIsRead());
        assertNotNull(saved.getValue().getSubmittedTime());
        assertEquals(21L, result.getId());
    }

    @Test
    void fallsBackToUsernameWhenNicknameIsBlank() {
        student.setNickname(" ");
        when(submissions.selectByUserAndKeyForUpdate(7L, "key-1")).thenReturn(stored());
        service.submit(11L, request());
        verify(submissions).insertIdempotent(argThat(s -> "student007".equals(s.getStudentName())), eq("key-1"));
    }

    @Test
    void staleStudentTokenCannotSubmitAfterRoleOrAccountStatusChanges() {
        student.setRoleCode("TEACHER");
        assertBusinessCode(403, () -> service.submit(11L, request()));
        student.setRoleCode("STUDENT");
        student.setStatus(0);
        assertBusinessCode(403, () -> service.submit(11L, request()));
        verifyNoInteractions(submissions, announcements, teams);
    }

    @Test
    void requiresAnEnabledTeamForNewSubmissions() {
        student.setTeamId(null);
        assertBusinessCode(403, () -> service.submit(11L, request()));
        student.setTeamId(3L);
        team.setStatus(0);
        assertBusinessCode(403, () -> service.submit(11L, request()));
        verify(submissions, never()).insertIdempotent(any(), anyString());
    }

    @Test
    void rejectsClosedOrOfflineActivities() {
        announcement.setSubmissionEnabled(false);
        assertBusinessCode(409, () -> service.submit(11L, request()));
        announcement.setSubmissionEnabled(true);
        announcement.setStatus(0);
        assertBusinessCode(404, () -> service.submit(11L, request()));
        when(announcements.selectByIdForUpdate(11L)).thenReturn(null);
        assertBusinessCode(404, () -> service.submit(11L, request()));
        verify(submissions, never()).insertIdempotent(any(), anyString());
    }

    @Test
    void successfulKeyCanBeRetriedAfterActivityCloses() {
        AnnouncementSubmissionVO previous = stored();
        when(submissions.selectByUserAndKey(7L, "key-1")).thenReturn(previous);
        announcement.setSubmissionEnabled(false);
        assertSame(previous, service.submit(11L, request()));
        verify(submissions, never()).insertIdempotent(any(), anyString());
        verifyNoInteractions(announcements, teams);
    }

    @Test
    void rejectsKeyReusedForDifferentContentOrActivity() {
        when(submissions.selectByUserAndKey(7L, "key-1")).thenReturn(stored());
        AnnouncementSubmissionRequest changed = request();
        changed.setContent("其他内容");
        assertBusinessCode(409, () -> service.submit(11L, changed));
        assertBusinessCode(409, () -> service.submit(12L, request()));
        verify(submissions, never()).insertIdempotent(any(), anyString());
    }

    @Test
    void concurrentDuplicateReturnsWinningRowWithoutOverwritingIt() {
        AnnouncementSubmissionVO winner = stored();
        when(submissions.insertIdempotent(any(), eq("key-1"))).thenReturn(0);
        when(submissions.selectByUserAndKeyForUpdate(7L, "key-1")).thenReturn(winner);
        assertSame(winner, service.submit(11L, request()));
        winner.setContent("其他并发请求内容");
        assertBusinessCode(409, () -> service.submit(11L, request()));
    }

    @Test
    void validatesRequiredFieldsLengthsAndHtml() {
        assertBusinessCode(400, () -> service.submit(11L, null));
        for (String invalid : List.of("", " ", "x".repeat(121), "<img src=x onerror=alert(1)>")) {
            AnnouncementSubmissionRequest request = request();
            request.setTitle(invalid);
            assertBusinessCode(400, () -> service.submit(11L, request));
        }
        for (String invalid : List.of("", " ", "x".repeat(20001), "<script>alert(1)</script>",
                "<body onload=alert(1)>正文</body>", "<html>正文</html>", "x\0y")) {
            AnnouncementSubmissionRequest request = request();
            request.setContent(invalid);
            assertBusinessCode(400, () -> service.submit(11L, request));
        }
        for (String invalid : List.of("", " ", "x".repeat(65))) {
            AnnouncementSubmissionRequest request = request();
            request.setSubmissionKey(invalid);
            assertBusinessCode(400, () -> service.submit(11L, request));
        }
        verify(submissions, never()).insertIdempotent(any(), anyString());
    }

    @Test
    void ownHistoryAlwaysUsesCurrentStudentAndSurvivesClosedActivity() {
        when(submissions.selectPage(11L, 7L, null, null, 0, 100)).thenReturn(List.of(stored()));
        when(submissions.countPage(11L, 7L, null, null)).thenReturn(1L);
        var page = service.listMine(11L, 1, 999);
        assertEquals(1L, page.getTotal());
        assertEquals(100, page.getPageSize());
        verify(submissions).selectPage(11L, 7L, null, null, 0, 100);
        verifyNoInteractions(announcements, teams);
    }

    @Test
    void everyAdminOperationRejectsStudentBeforeAccessingInbox() {
        assertBusinessCode(403, () -> service.listAdmin(null, null, null, 1, 10));
        assertBusinessCode(403, () -> service.getAdminDetail(21L));
        assertBusinessCode(403, () -> service.markRead(21L));
        verifyNoInteractions(submissions);
    }

    @Test
    void adminFiltersAndReadOperationUseExistingInboxOnly() {
        UserContext.set(CurrentUser.builder().userId(1L).roleCode("ADMIN").build());
        AuthUserPO admin = new AuthUserPO();
        admin.setId(1L);
        admin.setUserStatus(1);
        admin.setRoleStatus(1);
        admin.setRoleCode("ADMIN");
        when(authUsers.selectAuthUserById(1L)).thenReturn(admin);
        when(submissions.selectById(21L)).thenReturn(stored());
        service.listAdmin(11L, "  真实  ", false, 2, 20);
        verify(submissions).selectPage(11L, null, "真实", false, 20, 20);
        service.getAdminDetail(21L);
        service.markRead(21L);
        verify(submissions).markRead(21L);
        verifyNoInteractions(users, announcements, teams);
    }

    @Test
    void disabledAdminWithOldTokenCannotReadOrMarkInbox() {
        UserContext.set(CurrentUser.builder().userId(1L).roleCode("ADMIN").build());
        AuthUserPO admin = new AuthUserPO();
        admin.setId(1L);
        admin.setUserStatus(0);
        admin.setRoleStatus(1);
        admin.setRoleCode("ADMIN");
        when(authUsers.selectAuthUserById(1L)).thenReturn(admin);
        assertBusinessCode(403, () -> service.listAdmin(null, null, null, 1, 10));
        assertBusinessCode(403, () -> service.getAdminDetail(21L));
        assertBusinessCode(403, () -> service.markRead(21L));
        verifyNoInteractions(submissions);
    }

    private AnnouncementSubmissionRequest request() {
        AnnouncementSubmissionRequest request = new AnnouncementSubmissionRequest();
        request.setTitle("投稿标题");
        request.setContent("第一段\r\n第二段");
        request.setSubmissionKey("key-1");
        return request;
    }

    private AnnouncementSubmissionVO stored() {
        AnnouncementSubmissionVO stored = new AnnouncementSubmissionVO();
        stored.setId(21L);
        stored.setAnnouncementId(11L);
        stored.setStudentId(7L);
        stored.setTitle("投稿标题");
        stored.setContent("第一段\n第二段");
        return stored;
    }

    private void assertBusinessCode(int code, org.junit.jupiter.api.function.Executable executable) {
        assertEquals(code, assertThrows(BusinessException.class, executable).getCode());
    }
}
