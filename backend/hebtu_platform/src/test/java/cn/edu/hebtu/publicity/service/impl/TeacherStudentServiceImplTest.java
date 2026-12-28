package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.dto.StudentPasswordRequest;
import cn.edu.hebtu.publicity.entity.dto.TeacherStudentRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.pojo.SysRole;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class TeacherStudentServiceImplTest {
    private final TeacherStudentMapper students = mock(TeacherStudentMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final RoleMapper roles = mock(RoleMapper.class);
    private final AuditPermissionMapper audits = mock(AuditPermissionMapper.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private final TeacherStudentServiceImpl service = new TeacherStudentServiceImpl(students, users, roles, encoder, audits);
    private UserVO teacher;
    private UserVO student;

    @BeforeEach
    void setUp() {
        UserContext.set(CurrentUser.builder().userId(8L).roleCode("TEACHER").teamId(999L).build());
        teacher = user(8L, "TEACHER", 3L);
        student = user(42L, "STUDENT", 3L);
        when(users.selectUserVoById(8L)).thenReturn(teacher);
        when(students.selectTeacherForUpdate(8L)).thenReturn(teacher);
        when(students.selectStudent(8L, 3L, 42L)).thenReturn(student);
        when(students.selectStudentForUpdate(8L, 3L, 42L)).thenReturn(student);
        SysTeam team = new SysTeam();
        team.setId(3L);
        team.setRegionId(10L);
        team.setStatus(1);
        when(students.selectManagedTeamForUpdate(8L, 3L, 3L)).thenReturn(team);
        SysRole role = new SysRole();
        role.setId(30L);
        role.setRoleCode("STUDENT");
        role.setStatus(1);
        when(roles.selectByCode("STUDENT")).thenReturn(role);
        when(users.insert(any())).thenAnswer(invocation -> {
            invocation.getArgument(0, SysUser.class).setId(42L);
            return 1;
        });
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void usesDatabaseTeacherBindingInsteadOfStaleTokenForLists() {
        service.listTeams();
        verify(students).selectManagedTeams(8L, 3L);
        service.listStudents(1, 10, " student ", null, 1);
        verify(students).selectStudents(8L, 3L, "student", null, 1, 0, 10);
    }

    @Test
    void disabledOrReassignedTeacherTokenCannotReadOrWrite() {
        teacher.setStatus(0);
        assertCode(403, service::listTeams);
        assertCode(403, () -> service.createStudent(request()));
        teacher.setStatus(1);
        teacher.setRoleCode("STUDENT");
        assertCode(403, () -> service.resetPassword(42L, password()));
        verify(students, never()).updatePassword(anyLong(), anyString());
        verify(users, never()).insert(any());
    }

    @Test
    void createsIndividualStudentAccountWithForcedRoleAndEncodedPassword() {
        assertEquals(42L, service.createStudent(request()));
        ArgumentCaptor<SysUser> account = ArgumentCaptor.forClass(SysUser.class);
        verify(users).insert(account.capture());
        assertEquals(30L, account.getValue().getRoleId());
        assertEquals(3L, account.getValue().getTeamId());
        assertEquals(10L, account.getValue().getRegionId());
        assertTrue(encoder.matches("secret123", account.getValue().getPassword()));
        assertNotEquals("secret123", account.getValue().getPassword());
        verify(users).insertUserRole(42L, 30L);
    }

    @Test
    void deniesCreatingOrMovingStudentIntoUnmanagedTeam() {
        TeacherStudentRequest request = request();
        request.setTeamId(777L);
        assertCode(403, () -> service.createStudent(request));
        request.setPassword(null);
        assertCode(403, () -> service.updateStudent(42L, request));
        verify(students, never()).updateStudent(anyLong(), any(), any());
        verify(users, never()).insert(any());
    }

    @Test
    void everyMutationRequiresManagedSourceStudent() {
        StatusRequest status = new StatusRequest();
        status.setStatus(0);
        assertCode(403, () -> service.updateStatus(99L, status));
        assertCode(403, () -> service.resetPassword(99L, password()));
        assertCode(403, () -> service.updateStudent(99L, request()));
        assertCode(403, () -> service.getStudent(99L));
        verify(students, never()).updatePassword(anyLong(), anyString());
        verify(users, never()).updateStatus(anyLong(), anyInt());
    }

    @Test
    void refusesPrimaryStudentsWithPrivilegedSecondaryRole() {
        when(users.selectRoleIds(42L)).thenReturn(List.of(30L, 1L));
        SysRole ordinary = new SysRole();
        ordinary.setRoleCode("STUDENT");
        SysRole admin = new SysRole();
        admin.setRoleCode("ADMIN");
        when(roles.selectById(30L)).thenReturn(ordinary);
        when(roles.selectById(1L)).thenReturn(admin);
        assertCode(403, () -> service.resetPassword(42L, password()));
        admin.setRoleCode("TEACHER");
        assertCode(403, () -> service.getStudent(42L));
        verify(students, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void refusesHighLevelGlobalAndCrossTeamAuditAccounts() {
        for (AuditPermission permission : List.of(
                AuditPermission.builder().auditLevel(2).targetTeamId(3L).build(),
                AuditPermission.builder().auditLevel(3).targetTeamId(null).build(),
                AuditPermission.builder().auditLevel(1).targetTeamId(null).build(),
                AuditPermission.builder().auditLevel(1).targetTeamId(4L).build())) {
            when(audits.selectListByUserId(42L)).thenReturn(List.of(permission));
            assertCode(403, () -> service.resetPassword(42L, password()));
        }
        verify(students, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void allowsLocalLevelOnePromoterButRequiresAdminBeforeMovingTeams() {
        when(audits.selectListByUserId(42L)).thenReturn(List.of(
            AuditPermission.builder().auditLevel(1).targetTeamId(3L).build()));
        service.resetPassword(42L, password());
        verify(students).updatePassword(eq(42L), argThat(hash -> encoder.matches("new-secret", hash)));
        TeacherStudentRequest request = request();
        request.setPassword(null);
        request.setTeamId(4L);
        assertCode(409, () -> service.updateStudent(42L, request));
        verify(students, never()).updateStudent(anyLong(), any(), any());
    }

    @Test
    void updatesStudentWithoutChangingRoleOrPassword() {
        TeacherStudentRequest request = request();
        request.setPassword(null);
        service.updateStudent(42L, request);
        verify(students).updateStudent(eq(42L), argThat(value -> value.getPassword() == null
            && value.getTeamId().equals(3L) && value.getStatus().equals(1)), eq(10L));
        verify(users, never()).updatePrimaryRole(anyLong(), anyLong());
        verify(students, never()).updatePassword(anyLong(), anyString());
    }

    @Test
    void rejectsDuplicateUsernamesIncludingConcurrentUniqueConstraintFailure() {
        when(users.countByUsername("student42", null)).thenReturn(1);
        assertCode(409, () -> service.createStudent(request()));
        when(users.countByUsername("student42", null)).thenReturn(0);
        doThrow(new DuplicateKeyException("duplicate")).when(users).insert(any());
        assertCode(409, () -> service.createStudent(request()));
    }

    @Test
    void validatesPasswordLengthAndBcryptByteLimit() {
        for (String value : List.of("short", "a".repeat(73), "密".repeat(25))) {
            TeacherStudentRequest request = request();
            request.setPassword(value);
            assertCode(400, () -> service.createStudent(request));
        }
        TeacherStudentRequest request = request();
        request.setPassword("secret123");
        assertCode(400, () -> service.updateStudent(42L, request));
    }

    private TeacherStudentRequest request() {
        TeacherStudentRequest request = new TeacherStudentRequest();
        request.setUsername("student42");
        request.setNickname("学生姓名");
        request.setPassword("secret123");
        request.setTeamId(3L);
        return request;
    }

    private StudentPasswordRequest password() {
        StudentPasswordRequest request = new StudentPasswordRequest();
        request.setPassword("new-secret");
        return request;
    }

    private UserVO user(Long id, String role, Long teamId) {
        UserVO user = new UserVO();
        user.setId(id);
        user.setRoleCode(role);
        user.setTeamId(teamId);
        user.setStatus(1);
        return user;
    }

    private void assertCode(int code, org.junit.jupiter.api.function.Executable action) {
        assertEquals(code, assertThrows(BusinessException.class, action).getCode());
    }
}
