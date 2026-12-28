package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.StudentPasswordRequest;
import cn.edu.hebtu.publicity.entity.dto.TeacherStudentRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.SysRole;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.TeacherStudentMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ITeacherStudentService;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class TeacherStudentServiceImpl implements ITeacherStudentService {
    private final TeacherStudentMapper studentMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final BCryptPasswordEncoder passwordEncoder;
    private final AuditPermissionMapper auditPermissionMapper;

    @Override
    public List<TeamVO> listTeams() {
        UserVO teacher = requireTeacher();
        return studentMapper.selectManagedTeams(teacher.getId(), teacher.getTeamId());
    }

    @Override
    public PageVO<UserVO> listStudents(Integer pageNo, Integer pageSize, String keyword, Long teamId, Integer status) {
        UserVO teacher = requireTeacher();
        if (status != null) {
            validateStatus(status);
        }
        if (teamId != null && studentMapper.selectManagedTeams(teacher.getId(), teacher.getTeamId()).stream()
                .noneMatch(team -> Objects.equals(team.getId(), teamId))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能管理本人负责分队的学生");
        }
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        long offset = (long) (safePageNo - 1) * safePageSize;
        if (offset > Integer.MAX_VALUE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "页码超出范围");
        }
        String cleanKeyword = optionalText(keyword, 100, "搜索内容");
        return new PageVO<>(studentMapper.selectStudents(teacher.getId(), teacher.getTeamId(), cleanKeyword,
            teamId, status, (int) offset, safePageSize), safePageNo, safePageSize,
            studentMapper.countStudents(teacher.getId(), teacher.getTeamId(), cleanKeyword, teamId, status));
    }

    @Override
    public UserVO getStudent(Long studentId) {
        UserVO teacher = requireTeacher();
        requireId(studentId);
        UserVO student = studentMapper.selectStudent(teacher.getId(), teacher.getTeamId(), studentId);
        return requireManagedStudent(student);
    }

    @Override
    @Transactional
    public Long createStudent(TeacherStudentRequest request) {
        UserVO teacher = requireTeacherForUpdate();
        TeacherStudentRequest clean = validateRequest(request, null);
        String password = PasswordPolicy.validate(request.getPassword());
        SysTeam team = requireManagedTeam(teacher, clean.getTeamId());
        validateUniqueAccount(clean, null);
        SysRole role = roleMapper.selectByCode(RoleCode.STUDENT.getCode());
        if (role == null || !Integer.valueOf(1).equals(role.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "学生角色未启用，请联系管理员");
        }
        SysUser user = new SysUser();
        user.setUsername(clean.getUsername());
        user.setNickname(clean.getNickname());
        user.setPhone(clean.getPhone());
        user.setTeamId(team.getId());
        user.setRegionId(team.getRegionId());
        user.setRoleId(role.getId());
        user.setStatus(clean.getStatus());
        user.setPassword(passwordEncoder.encode(password));
        try {
            userMapper.insert(user);
            userMapper.insertUserRole(user.getId(), role.getId());
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ResultCode.CONFLICT, "账号或手机号已存在");
        }
        return user.getId();
    }

    @Override
    @Transactional
    public void updateStudent(Long studentId, TeacherStudentRequest request) {
        UserVO teacher = requireTeacherForUpdate();
        UserVO existing = requireManagedStudentForUpdate(teacher, studentId);
        if (request != null && request.getPassword() != null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请通过重置密码操作修改密码");
        }
        TeacherStudentRequest clean = validateRequest(request, existing);
        if (!Objects.equals(existing.getTeamId(), clean.getTeamId())
                && auditPermissionMapper.selectListByUserId(studentId).stream()
                    .anyMatch(permission -> Integer.valueOf(1).equals(permission.getAuditLevel()))) {
            throw new BusinessException(ResultCode.CONFLICT, "请先由管理员调整该学生的分队审核权限后再换队");
        }
        SysTeam team = requireManagedTeam(teacher, clean.getTeamId());
        validateUniqueAccount(clean, studentId);
        try {
            studentMapper.updateStudent(studentId, clean, team.getRegionId());
        } catch (DuplicateKeyException exception) {
            throw new BusinessException(ResultCode.CONFLICT, "账号或手机号已存在");
        }
    }

    @Override
    @Transactional
    public void updateStatus(Long studentId, StatusRequest request) {
        UserVO teacher = requireTeacherForUpdate();
        requireManagedStudentForUpdate(teacher, studentId);
        Integer status = request == null ? null : request.getStatus();
        validateStatus(status);
        userMapper.updateStatus(studentId, status);
    }

    @Override
    @Transactional
    public void resetPassword(Long studentId, StudentPasswordRequest request) {
        UserVO teacher = requireTeacherForUpdate();
        requireManagedStudentForUpdate(teacher, studentId);
        String password = PasswordPolicy.validate(request == null ? null : request.getPassword());
        studentMapper.updatePassword(studentId, passwordEncoder.encode(password));
    }

    private UserVO requireTeacher() {
        Long id = UserContext.requireCurrentUser().getUserId();
        UserVO teacher = id == null ? null : userMapper.selectUserVoById(id);
        return validateTeacher(teacher);
    }

    private UserVO requireTeacherForUpdate() {
        Long id = UserContext.requireCurrentUser().getUserId();
        return validateTeacher(id == null ? null : studentMapper.selectTeacherForUpdate(id));
    }

    private UserVO validateTeacher(UserVO teacher) {
        if (teacher == null || !Integer.valueOf(1).equals(teacher.getStatus()) || !RoleCode.isTeacher(teacher.getRoleCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅启用的教师账号可以管理学生");
        }
        return teacher;
    }

    private UserVO requireManagedStudentForUpdate(UserVO teacher, Long studentId) {
        requireId(studentId);
        return requireManagedStudent(studentMapper.selectStudentForUpdate(teacher.getId(), teacher.getTeamId(), studentId));
    }

    private UserVO requireManagedStudent(UserVO student) {
        if (student == null || !RoleCode.isStudent(student.getRoleCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能管理本人负责分队的普通学生账号");
        }
        // Recheck every bound role as well as the primary role before exposing or changing an account.
        for (Long roleId : userMapper.selectRoleIds(student.getId())) {
            SysRole role = roleMapper.selectById(roleId);
            if (role == null || !RoleCode.isStudent(role.getRoleCode())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "不能管理具有教师或管理员等附加权限的账号");
            }
        }
        if (auditPermissionMapper.selectListByUserId(student.getId()).stream().anyMatch(permission ->
                (permission.getAuditLevel() != null && permission.getAuditLevel() >= 2)
                || (Integer.valueOf(1).equals(permission.getAuditLevel())
                    && !Objects.equals(permission.getTargetTeamId(), student.getTeamId())))) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能管理具有高层级或跨分队审核权限的账号");
        }
        student.setRoleId(null);
        student.setRoleIds(null);
        return student;
    }

    private SysTeam requireManagedTeam(UserVO teacher, Long teamId) {
        requireId(teamId);
        SysTeam team = studentMapper.selectManagedTeamForUpdate(teacher.getId(), teacher.getTeamId(), teamId);
        if (team == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能选择本人负责的启用分队");
        }
        return team;
    }

    private TeacherStudentRequest validateRequest(TeacherStudentRequest request, UserVO existing) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "学生资料不能为空");
        }
        TeacherStudentRequest clean = new TeacherStudentRequest();
        clean.setUsername(requiredText(request.getUsername(), 50, "账号"));
        clean.setNickname(requiredText(request.getNickname(), 50, "姓名"));
        clean.setPhone(optionalText(request.getPhone(), 20, "手机号"));
        clean.setTeamId(request.getTeamId());
        clean.setStatus(request.getStatus() == null ? (existing == null ? 1 : existing.getStatus()) : request.getStatus());
        validateStatus(clean.getStatus());
        return clean;
    }

    private void validateUniqueAccount(TeacherStudentRequest request, Long excludeId) {
        if (userMapper.countByUsername(request.getUsername(), excludeId) > 0
                || (request.getPhone() != null && userMapper.countByPhone(request.getPhone(), excludeId) > 0)) {
            throw new BusinessException(ResultCode.CONFLICT, "账号或手机号已存在");
        }
    }

    private String requiredText(String value, int maximum, String name) {
        String text = optionalText(value, maximum, name);
        if (text == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, name + "不能为空");
        }
        return text;
    }

    private String optionalText(String value, int maximum, String name) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String text = value.trim();
        if (text.length() > maximum || text.indexOf('\0') >= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, name + "格式或长度不正确");
        }
        return text;
    }

    private void validateStatus(Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态只能为 0 或 1");
        }
    }

    private void requireId(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "ID 不能为空");
        }
    }
}
