package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialDecisionRequest;
import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialRequest;
import cn.edu.hebtu.publicity.entity.pojo.PracticeMaterial;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.PracticeMaterialMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.TeacherStudentMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanUtils;

class PracticeMaterialServiceImplTest {
    private final PracticeMaterialMapper materials = mock(PracticeMaterialMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final TeamMapper teams = mock(TeamMapper.class);
    private final TeacherStudentMapper teacherTeams = mock(TeacherStudentMapper.class);
    private final AuthMapper authUsers = mock(AuthMapper.class);
    private final AtomicReference<PracticeMaterial> stored = new AtomicReference<>();
    private PracticeMaterialServiceImpl service;
    private UserVO actor;
    private SysTeam team;

    @BeforeEach
    void setUp() {
        AuthProperties auth = new AuthProperties();
        auth.setEnabled(true);
        service = new PracticeMaterialServiceImpl(materials, users, teams, teacherTeams,
            new PermissionServiceImpl(authUsers, auth, mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class)), new ObjectMapper());
        actor = new UserVO();
        actor.setId(7L);
        actor.setUsername("student007");
        actor.setNickname("真实姓名");
        actor.setRoleCode("STUDENT");
        actor.setStatus(1);
        actor.setTeamId(3L);
        when(authUsers.selectAuthUserById(7L)).thenAnswer(call -> {
            AuthUserPO user = new AuthUserPO();
            user.setId(actor.getId());
            user.setRoleCode(actor.getRoleCode());
            user.setUserStatus(actor.getStatus());
            user.setRoleStatus(1);
            return user;
        });
        token("STUDENT");
        when(users.selectUserVoById(7L)).thenReturn(actor);
        when(materials.selectAuthorForUpdate(7L)).thenReturn(actor);
        team = new SysTeam();
        team.setId(3L);
        team.setTeamName("当前分队");
        team.setStatus(1);
        when(teams.selectById(3L)).thenReturn(team);
        when(materials.selectTeamForUpdate(3L)).thenReturn(team);
        when(materials.selectByAuthorAndKey(7L, "request-1")).thenAnswer(call -> stored.get());
        when(materials.selectByAuthorAndKeyForUpdate(7L, "request-1")).thenAnswer(call -> stored.get());
        when(materials.insertIdempotent(any())).thenAnswer(call -> {
            PracticeMaterial copy = new PracticeMaterial();
            BeanUtils.copyProperties(call.getArgument(0), copy);
            copy.setId(21L);
            stored.compareAndSet(null, copy);
            return 1;
        });
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void createsSeparatePendingMaterialWithFreshStudentIdentityAndTeam() {
        PracticeMaterialVO result = service.submit(request());
        assertEquals(7L, result.getAuthorId());
        assertEquals("真实姓名", result.getAuthorName());
        assertEquals(3L, result.getTeamId());
        assertEquals("当前分队", result.getTeamName());
        assertEquals("第一段\n第二段", result.getContent());
        assertEquals("PENDING", result.getStatus());
        assertEquals(0, result.getVersion());
        assertTrue(result.getImageUrls().isEmpty());
        assertNotNull(result.getSubmittedTime());
        assertEquals(64, stored.get().getSubmissionHash().length());
        verify(materials).selectAuthorForUpdate(7L);
        verify(materials).selectTeamForUpdate(3L);
        verifyNoInteractions(teacherTeams);
    }

    @Test
    void rejectsForgedStudentTeamAndRequiresCurrentEnabledTeam() {
        PracticeMaterialRequest forged = request();
        forged.setTeamId(999L);
        code(403, () -> service.submit(forged));
        actor.setTeamId(null);
        code(403, () -> service.submit(request()));
        assertTrue(service.listTeams().isEmpty());
        actor.setTeamId(3L);
        team.setStatus(0);
        code(403, () -> service.submit(request()));
        assertTrue(service.listTeams().isEmpty());
        verify(materials, never()).insertIdempotent(any());
    }

    @Test
    void teacherCanOnlySelectManagedTeamAndNoTeamOptionsStayEmpty() {
        actor.setRoleCode("INSTRUCTOR");
        token("INSTRUCTOR");
        SysTeam managed = new SysTeam();
        managed.setId(4L);
        managed.setStatus(1);
        managed.setTeamName("负责分队");
        when(teacherTeams.selectManagedTeamForUpdate(7L, 3L, 4L)).thenReturn(managed);
        PracticeMaterialRequest allowed = request();
        allowed.setTeamId(4L);
        assertEquals(4L, service.submit(allowed).getTeamId());
        stored.set(null);
        PracticeMaterialRequest forged = request();
        forged.setTeamId(999L);
        code(403, () -> service.submit(forged));
        actor.setTeamId(null);
        when(teacherTeams.selectManagedTeams(7L, null)).thenReturn(List.of());
        assertTrue(service.listTeams().isEmpty());
        code(400, () -> service.submit(request()));
    }

    @Test
    void teacherWithOneManagedTeamCanUseItWithoutLegacyBoundTeam() {
        actor.setRoleCode("TEACHER");
        actor.setTeamId(null);
        TeamVO option = new TeamVO();
        option.setId(3L);
        when(teacherTeams.selectManagedTeams(7L, null)).thenReturn(List.of(option));
        when(teacherTeams.selectManagedTeamForUpdate(7L, null, 3L)).thenReturn(team);
        assertEquals(3L, service.submit(request()).getTeamId());
    }

    @Test
    void disabledOrReassignedAccountCannotUseOldStudentToken() {
        actor.setStatus(0);
        code(403, () -> service.submit(request()));
        code(403, () -> service.listMine(1, 10, null, null));
        actor.setStatus(1);
        actor.setRoleCode("REGION_DIRECTOR");
        code(403, () -> service.submit(request()));
        code(403, () -> service.getMine(21L));
        verify(materials, never()).insertIdempotent(any());
    }

    @Test
    void mineQueriesAlwaysBindCurrentAuthorEvenWithoutTeam() {
        service.submit(request());
        when(materials.selectById(21L, 7L)).thenAnswer(call -> stored.get());
        actor.setTeamId(null);
        assertEquals(21L, service.getMine(21L).getId());
        code(404, () -> service.getMine(22L));
        when(materials.selectPage(7L, "MICRO", "PENDING", null, null, 0, 100)).thenReturn(List.of(stored.get()));
        when(materials.countPage(7L, "MICRO", "PENDING", null, null)).thenReturn(1L);
        assertEquals(1L, service.listMine(1, 999, "MICRO", "PENDING").getTotal());
        verify(materials, never()).selectById(anyLong(), isNull());
        verify(materials).selectPage(7L, "MICRO", "PENDING", null, null, 0, 100);
    }

    @Test
    void identicalRetryReturnsOriginalAfterTeamChangeWithoutDuplicate() {
        PracticeMaterialVO first = service.submit(request());
        actor.setTeamId(null);
        PracticeMaterialVO second = service.submit(request());
        assertEquals(first, second);
        assertEquals(3L, second.getTeamId());
        verify(materials, times(1)).insertIdempotent(any());
        PracticeMaterialRequest changed = request();
        changed.setEventPeople("不同人物");
        code(409, () -> service.submit(changed));
    }

    @Test
    void concurrentDuplicateCannotOverwriteWinningContent() {
        doAnswer(call -> {
            PracticeMaterial copy = new PracticeMaterial();
            BeanUtils.copyProperties(call.getArgument(0), copy);
            copy.setId(22L);
            copy.setSubmissionHash("another-request-hash");
            stored.set(copy);
            return 0;
        }).when(materials).insertIdempotent(any());
        code(409, () -> service.submit(request()));
        assertEquals("another-request-hash", stored.get().getSubmissionHash());
        verify(materials).selectByAuthorAndKeyForUpdate(7L, "request-1");
    }

    @Test
    void lightNeedsOwnedImagesAndSupportsLocalUploadFallback() {
        PracticeMaterialRequest request = request();
        request.setKind("LIGHT");
        code(400, () -> service.submit(request));
        request.setImageUrls(List.of("https://cdn.example.com/photo.jpg", "/uploads/mini-attachment/photo.webp"));
        code(403, () -> service.submit(request));
        when(materials.countOwnedImage(7L, "https://cdn.example.com/photo.jpg")).thenReturn(1);
        code(403, () -> service.submit(request));
        when(materials.countOwnedImage(7L, "/uploads/mini-attachment/photo.webp")).thenReturn(1);
        assertEquals(request.getImageUrls(), service.submit(request).getImageUrls());
        verify(materials, times(2)).countOwnedImage(7L, "/uploads/mini-attachment/photo.webp");
    }

    @Test
    void validatesAllRequiredMetadataLengthsPlainTextAndImages() {
        code(400, () -> service.submit(null));
        List<Consumer<PracticeMaterialRequest>> invalid = List.of(
            r -> r.setKind("OTHER"), r -> r.setTitle(" "), r -> r.setContent(null),
            r -> r.setEventTime(null), r -> r.setEventLocation(" "), r -> r.setEventPeople(""),
            r -> r.setEventDescription(null), r -> r.setSubmissionKey(""),
            r -> r.setTitle("x".repeat(121)), r -> r.setContent("x".repeat(20001)),
            r -> r.setEventTime("x".repeat(101)), r -> r.setEventLocation("x".repeat(201)),
            r -> r.setEventPeople("x".repeat(301)), r -> r.setEventDescription("x".repeat(2001)),
            r -> r.setSubmissionKey("x".repeat(65)), r -> r.setContent("<body onload=alert(1)>正文</body>"),
            r -> r.setEventPeople("<script>alert(1)</script>"), r -> r.setEventDescription("a\0b"),
            r -> r.setImageUrls(java.util.Collections.nCopies(10, "https://cdn.example.com/a.jpg")),
            r -> r.setImageUrls(List.of("https://cdn.example.com/a.jpg", "https://cdn.example.com/a.jpg")),
            r -> r.setImageUrls(List.of("javascript:alert(1)")),
            r -> r.setImageUrls(List.of("//outside.example/a.jpg")),
            r -> r.setImageUrls(List.of("https://cdn.example.com/script.svg"))
        );
        for (Consumer<PracticeMaterialRequest> change : invalid) {
            PracticeMaterialRequest request = request();
            change.accept(request);
            code(400, () -> service.submit(request));
        }
        verify(materials, never()).insertIdempotent(any());
    }

    @Test
    void allInboxOperationsDenyTeachersStudentsAndLegacyAdminAliases() {
        for (String role : List.of("STUDENT", "TEACHER", "PROPAGANDA_ADMIN", "DEPARTMENT_ADMIN", "STUDENT_ADMIN")) {
            actor.setRoleCode(role);
            token("ADMIN");
            code(403, () -> service.listAdmin(1, 10, null, null, null, null));
            code(403, () -> service.getAdmin(21L));
            code(403, () -> service.summarize(null, null, null));
            code(403, () -> service.decide(21L, decision("ADOPTED", 0)));
        }
        actor.setRoleCode("ADMIN");
        actor.setStatus(0);
        code(403, () -> service.summarize(null, null, null));
        verify(materials, never()).selectPage(any(), any(), any(), any(), any(), anyInt(), anyInt());
        verify(materials, never()).decide(anyLong(), anyString(), anyInt(), anyLong(), any());
    }

    @Test
    void adminFiltersAndSummaryShareKindTeamKeywordButSummaryIncludesAllStatuses() {
        admin();
        when(materials.selectPage(null, "LIGHT", "ADOPTED", 3L, "学校", 10, 10)).thenReturn(List.of());
        service.listAdmin(2, 10, "LIGHT", "ADOPTED", 3L, " 学校 ");
        service.summarize("LIGHT", 3L, " 学校 ");
        verify(materials).selectPage(null, "LIGHT", "ADOPTED", 3L, "学校", 10, 10);
        verify(materials).summarize(null, "LIGHT", null, 3L, "学校");
        code(400, () -> service.listAdmin(1, 10, "OTHER", null, null, null));
        code(400, () -> service.listAdmin(1, 10, null, "OTHER", null, null));
        code(400, () -> service.listAdmin(Integer.MAX_VALUE, 100, null, null, null, null));
    }

    @Test
    void adoptionRecordsAdministratorAndRetainsOriginalTeam() {
        service.submit(request());
        admin();
        when(materials.selectById(21L, null)).thenAnswer(call -> stored.get());
        when(materials.decide(eq(21L), eq("ADOPTED"), eq(0), eq(7L), any())).thenReturn(1);
        PracticeMaterialVO result = service.decide(21L, decision("ADOPTED", 0));
        assertEquals("ADOPTED", result.getStatus());
        assertEquals(1, result.getVersion());
        assertEquals(7L, result.getDecidedBy());
        assertNotNull(result.getDecidedTime());
        assertEquals(3L, result.getTeamId());
        assertEquals("当前分队", result.getTeamName());
    }

    @Test
    void staleDecisionAndConcurrentOppositeDecisionCannotOverwrite() {
        service.submit(request());
        admin();
        when(materials.selectById(21L, null)).thenAnswer(call -> stored.get());
        stored.get().setVersion(1);
        code(409, () -> service.decide(21L, decision("ADOPTED", 0)));
        verify(materials, never()).decide(anyLong(), anyString(), anyInt(), anyLong(), any());
        code(409, () -> service.decide(21L, decision("REJECTED", 1)));
        verify(materials).decide(eq(21L), eq("REJECTED"), eq(1), eq(7L), any());
    }

    @Test
    void sameDecisionIsIdempotentAndCorrectionRequiresLatestVersion() {
        service.submit(request());
        admin();
        stored.get().setStatus("ADOPTED");
        stored.get().setVersion(1);
        when(materials.selectById(21L, null)).thenAnswer(call -> stored.get());
        assertEquals(1, service.decide(21L, decision("ADOPTED", 0)).getVersion());
        verify(materials, never()).decide(anyLong(), anyString(), anyInt(), anyLong(), any());
        when(materials.decide(eq(21L), eq("REJECTED"), eq(1), eq(7L), any())).thenReturn(1);
        assertEquals("REJECTED", service.decide(21L, decision("REJECTED", 1)).getStatus());
        code(400, () -> service.decide(21L, decision("PENDING", 2)));
        code(400, () -> service.decide(21L, decision("ADOPTED", -1)));
        code(400, () -> service.decide(21L, decision("ADOPTED", null)));
    }

    private void admin() {
        actor.setRoleCode("SYSTEM_ADMIN");
        token("SYSTEM_ADMIN");
    }

    private void token(String role) {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode(role).teamId(999L).username("过期姓名").build());
    }

    private PracticeMaterialRequest request() {
        PracticeMaterialRequest request = new PracticeMaterialRequest();
        request.setKind("MICRO");
        request.setTitle("实习记录");
        request.setContent("第一段\r\n第二段");
        request.setEventTime("2026年9月14日上午");
        request.setEventLocation("实习学校教室");
        request.setEventPeople("实习学生与指导教师");
        request.setEventDescription("指导教师带领学生开展教学研讨");
        request.setSubmissionKey("request-1");
        return request;
    }

    private PracticeMaterialDecisionRequest decision(String status, Integer version) {
        PracticeMaterialDecisionRequest request = new PracticeMaterialDecisionRequest();
        request.setStatus(status);
        request.setVersion(version);
        return request;
    }

    private void code(int expected, Runnable action) {
        assertEquals(expected, assertThrows(BusinessException.class, action::run).getCode());
    }
}
