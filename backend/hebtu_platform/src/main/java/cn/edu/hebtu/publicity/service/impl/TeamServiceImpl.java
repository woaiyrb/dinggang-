package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.InstructorRequest;
import cn.edu.hebtu.publicity.entity.dto.TeamRequest;
import cn.edu.hebtu.publicity.entity.enums.DataScope;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.SysRegion;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamImageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AttachmentMapper;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.RegionMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IFileUploadService;
import cn.edu.hebtu.publicity.service.ITeamService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * 分队管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements ITeamService {

    private static final int DEFAULT_STATUS = 1;

    private static final int DEFAULT_PAGE_NO = 1;

    private static final int DEFAULT_PAGE_SIZE = 10;

    private static final int MAX_PAGE_SIZE = 100;

    private static final String TEAM_IMAGE_BIZ_TYPE = "team_image";

    private static final String TEAM_AVATAR_BIZ_TYPE = "team_avatar";

    private static final int TEAM_PROPAGANDA_AUDIT_LEVEL = 1;

    private final TeamMapper teamMapper;

    private final RegionMapper regionMapper;

    private final UserMapper userMapper;

    private final AttachmentMapper attachmentMapper;

    private final AuthMapper authMapper;

    private final IFileUploadService fileUploadService;

    private final PermissionService permissionService;

    private final AuthProperties authProperties;

    private final AuditPermissionMapper auditPermissionMapper;

    /**
     * 分页查询分队。
     *
     * @param pageNo 页码
     * @param pageSize 每页数量
     * @param keyword 搜索关键字
     * @return 分队分页
     */
    @Override
    public PageVO<TeamVO> pageTeams(Integer pageNo, Integer pageSize, String keyword) {
        permissionService.requireAnyRole(RoleCode.ADMIN.getCode(), RoleCode.TEACHER.getCode(), RoleCode.STUDENT.getCode());
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        CurrentUser currentUser = UserContext.getCurrentUser().orElse(null);
        Long scopeTeamId = permissionService.resolveScopeTeamId(currentUser);
        Long scopeRegionId = permissionService.resolveScopeRegionId(currentUser);
        String cleanKeyword = normalizeText(keyword);
        return new PageVO<>(
            teamMapper.selectPage(cleanKeyword, scopeTeamId, scopeRegionId, offset, safePageSize),
            safePageNo,
            safePageSize,
            teamMapper.countPage(cleanKeyword, scopeTeamId, scopeRegionId)
        );
    }

    /**
     * 查询分队详情。
     *
     * @param teamId 分队 ID
     * @return 分队详情
     */
    @Override
    public TeamVO getTeam(Long teamId) {
        permissionService.requireAnyRole(RoleCode.ADMIN.getCode(), RoleCode.TEACHER.getCode(), RoleCode.STUDENT.getCode());
        requireId(teamId, "分队 ID 不能为空");
        TeamVO team = teamMapper.selectVoById(teamId);
        if (team == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        requireTeamVisible(team);
        return team;
    }

    @Override
    public TeamVO getPublicTeam(Long teamId) {
        requireId(teamId, "Team ID cannot be empty");
        TeamVO team = teamMapper.selectVoById(teamId);
        if (team == null || Integer.valueOf(0).equals(team.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Team does not exist");
        }
        return team;
    }

    /**
     * 查询启用分队选项。
     *
     * @return 分队列表
     */
    @Override
    public List<TeamVO> listTeamOptions() {
        return teamMapper.selectActiveOptions();
    }

    /**
     * 创建分队。
     *
     * @param request 分队请求
     * @return 分队 ID
     */
    @Override
    public Long createTeam(TeamRequest request) {
        permissionService.requireAdmin();
        validateTeamRequest(request, null);
        SysTeam team = buildTeam(null, request);
        teamMapper.insert(team);
        return team.getId();
    }

    /**
     * 修改分队。
     *
     * @param teamId 分队 ID
     * @param request 分队请求
     */
    @Override
    public void updateTeam(Long teamId, TeamRequest request) {
        permissionService.requireAnyRole(RoleCode.ADMIN.getCode(), RoleCode.TEACHER.getCode());
        requireId(teamId, "分队 ID 不能为空");
        SysTeam existingTeam = teamMapper.selectById(teamId);
        if (existingTeam == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        requireTeamVisible(existingTeam);
        validateTeamRequest(request, teamId);
        teamMapper.update(buildTeam(teamId, request));
    }

    /**
     * 删除分队。
     *
     * @param teamId 分队 ID
     */
    @Override
    public void deleteTeam(Long teamId) {
        permissionService.requireAdmin();
        requireId(teamId, "分队 ID 不能为空");
        SysTeam existingTeam = teamMapper.selectById(teamId);
        if (existingTeam == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        requireTeamVisible(existingTeam);
        if (teamMapper.disable(teamId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
    }

    /**
     * 分配驻县教师。
     *
     * @param teamId 分队 ID
     * @param request 教师请求
     */
    @Override
    public void assignInstructor(Long teamId, InstructorRequest request) {
        permissionService.requireAdmin();
        requireId(teamId, "分队 ID 不能为空");
        Long instructorId = request == null ? null : request.getInstructorId();
        requireId(instructorId, "驻县教师不能为空");
        SysTeam existingTeam = teamMapper.selectById(teamId);
        if (existingTeam == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        requireTeamVisible(existingTeam);
        AuthUserPO instructor = authMapper.selectAuthUserById(instructorId);
        requireInstructorUser(instructor);
        teamMapper.updateInstructor(teamId, instructorId);
    }

    /**
     * 标记或取消优秀团队。
     *
     * @param teamId 分队 ID
     * @param request 优秀团队修改请求
     */
    @Override
    public void updateFeatured(Long teamId, cn.edu.hebtu.publicity.entity.dto.TeamFeaturedRequest request) {
        permissionService.requireAdmin();
        requireId(teamId, "分队 ID 不能为空");
        if (request == null || request.getStatus() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态不能为空");
        }
        Integer isFeatured = request.getStatus();
        if (isFeatured != 0 && isFeatured != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
        SysTeam existingTeam = teamMapper.selectById(teamId);
        if (existingTeam == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        String featuredImageUrl = null;
        if (isFeatured == 1) {
            featuredImageUrl = normalizeText(request.getFeaturedImageUrl());
        }
        teamMapper.updateFeatured(teamId, isFeatured, featuredImageUrl);
    }

    /**
     * 查询分队成员。
     *
     * @param teamId 分队 ID
     * @param pageNo 页码
     * @param pageSize 每页数量
     * @return 成员分页
     */
    @Override
    public PageVO<UserVO> pageMembers(Long teamId, Integer pageNo, Integer pageSize, String keyword, String roleCode) {
        permissionService.requireAnyRole(RoleCode.ADMIN.getCode(), RoleCode.TEACHER.getCode(), RoleCode.STUDENT.getCode());
        requireId(teamId, "分队 ID 不能为空");
        SysTeam existingTeam = teamMapper.selectById(teamId);
        if (existingTeam == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        requireTeamVisible(existingTeam);
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanKeyword = normalizeText(keyword);
        String cleanRoleCode = normalizeRoleCode(roleCode);
        List<UserVO> users = userMapper.selectPage(cleanKeyword, teamId, cleanRoleCode, null, null, null, offset, safePageSize);
        long total = userMapper.countPage(cleanKeyword, teamId, cleanRoleCode, null, null, null);
        return new PageVO<>(users, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<UserVO> pagePublicMembers(Long teamId, Integer pageNo, Integer pageSize, String keyword, String roleCode) {
        getPublicTeam(teamId);
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanKeyword = normalizeText(keyword);
        String cleanRoleCode = normalizeRoleCode(roleCode);
        List<UserVO> users = userMapper.selectPage(cleanKeyword, teamId, cleanRoleCode, null, null, null, offset, safePageSize);
        users.forEach(user -> {
            user.setPhone(null);
            user.setRoleIds(null);
        });
        long total = userMapper.countPage(cleanKeyword, teamId, cleanRoleCode, null, null, null);
        return new PageVO<>(users, safePageNo, safePageSize, total);
    }

    @Override
    public List<TeamImageVO> listTeamImages(Long teamId) {
        requireId(teamId, "分队 ID 不能为空");
        getTeam(teamId);
        return attachmentMapper.selectTeamImages(TEAM_IMAGE_BIZ_TYPE, teamId);
    }

    @Override
    public List<TeamImageVO> listPublicTeamImages(Long teamId) {
        requireId(teamId, "分队 ID 不能为空");
        getPublicTeam(teamId);
        return attachmentMapper.selectTeamImages(TEAM_IMAGE_BIZ_TYPE, teamId);
    }

    @Override
    public List<TeamImageVO> listMyTeamImages() {
        Long teamId = requireCurrentTeamId();
        getTeam(teamId);
        return attachmentMapper.selectTeamImages(TEAM_IMAGE_BIZ_TYPE, teamId);
    }

    @Override
    public TeamImageVO uploadMyTeamImage(MultipartFile file) {
        Long teamId = requireCurrentTeamId();
        getTeam(teamId);
        requireTeamPropagandist(teamId);
        FileUploadResponseVO uploadResult = fileUploadService.upload(file, TEAM_IMAGE_BIZ_TYPE);
        attachmentMapper.bindBizByUrl(uploadResult.getUrl(), TEAM_IMAGE_BIZ_TYPE, teamId);
        TeamImageVO image = attachmentMapper.selectTeamImageByUrl(TEAM_IMAGE_BIZ_TYPE, teamId, uploadResult.getUrl());
        if (image == null) {
            image = new TeamImageVO();
            image.setUrl(uploadResult.getUrl());
            image.setFileName(uploadResult.getFileName());
            image.setFileType(uploadResult.getFileType());
            image.setFileSize(uploadResult.getFileSize());
        }
        return image;
    }

    @Override
    public void deleteMyTeamImage(Long imageId) {
        Long teamId = requireCurrentTeamId();
        getTeam(teamId);
        requireTeamPropagandist(teamId);
        requireId(imageId, "Image ID cannot be empty");
        if (attachmentMapper.deleteByIdAndBiz(imageId, TEAM_IMAGE_BIZ_TYPE, teamId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "Image does not exist");
        }
    }

    @Override
    public boolean canManageMyTeamAvatar() {
        Long teamId = UserContext.requireCurrentUser().getTeamId();
        return teamId != null && canManageTeamAvatar(teamId);
    }

    @Override
    public FileUploadResponseVO uploadTeamAvatar(Long teamId, MultipartFile file) {
        requireId(teamId, "分队 ID 不能为空");
        getTeam(teamId);
        requireTeamPropagandist(teamId);
        FileUploadResponseVO uploadResult = fileUploadService.upload(file, TEAM_AVATAR_BIZ_TYPE);
        attachmentMapper.bindBizByUrl(uploadResult.getUrl(), TEAM_AVATAR_BIZ_TYPE, teamId);
        if (teamMapper.updateAvatar(teamId, uploadResult.getUrl()) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分队不存在");
        }
        return uploadResult;
    }

    @Override
    public boolean canManageTeamAvatar(Long teamId) {
        requireId(teamId, "分队 ID 不能为空");
        try {
            // Both permission queries follow the same account, team and L1 checks as uploading.
            getTeam(teamId);
            return hasTeamPropagandistPermission(teamId);
        } catch (BusinessException exception) {
            if (exception.getCode() == ResultCode.FORBIDDEN.getCode()
                || exception.getCode() == ResultCode.NOT_FOUND.getCode()) {
                return false;
            }
            throw exception;
        }
    }

    private Long requireCurrentTeamId() {
        Long teamId = UserContext.requireCurrentUser().getTeamId();
        if (teamId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "您尚未加入任何分队");
        }
        return teamId;
    }

    private void requireTeamVisible(SysTeam team) {
        if (team == null) {
            return;
        }
        TeamVO teamVO = teamMapper.selectVoById(team.getId());
        requireTeamVisible(teamVO);
    }

    private void requireTeamVisible(TeamVO team) {
        if (team == null) {
            return;
        }
        CurrentUser currentUser = UserContext.getCurrentUser().orElse(null);
        DataScope dataScope = permissionService.resolveDataScope(currentUser);
        if (dataScope == DataScope.ALL) {
            return;
        }
        if (dataScope == DataScope.REGION) {
            Long regionId = permissionService.resolveScopeRegionId(currentUser);
            if (regionId != null && regionId.equals(team.getRegionId())) {
                return;
            }
        }
        if (dataScope == DataScope.TEAM || dataScope == DataScope.SELF) {
            Long teamId = permissionService.resolveScopeTeamId(currentUser);
            if (teamId != null && teamId.equals(team.getId())) {
                return;
            }
        }
        throw new BusinessException(ResultCode.FORBIDDEN);
    }

    private SysTeam buildTeam(Long teamId, TeamRequest request) {
        SysTeam team = new SysTeam();
        team.setId(teamId);
        team.setTeamName(request.getTeamName().trim());
        team.setRegionId(request.getRegionId());
        team.setRegion(resolveRegionName(request));
        team.setSchoolName(normalizeText(request.getSchoolName()));
        team.setBannerUrl(normalizeText(request.getBannerUrl()));
        team.setCoverUrl(normalizeText(request.getCoverUrl()));
        team.setIntro(normalizeText(request.getIntro()));
        team.setInstructorId(request.getInstructorId());
        team.setSortOrder(0);
        team.setStatus(request.getStatus() == null ? DEFAULT_STATUS : request.getStatus());
        if (teamId != null) {
            SysTeam existing = teamMapper.selectById(teamId);
            team.setIsFeatured(existing != null ? existing.getIsFeatured() : 0);
        } else {
            team.setIsFeatured(0);
        }
        return team;
    }

    private String resolveRegionName(TeamRequest request) {
        if (request.getRegionId() == null) {
            return normalizeText(request.getRegion());
        }
        SysRegion region = regionMapper.selectById(request.getRegionId());
        if (region == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "区域不存在");
        }
        return region.getRegionName();
    }

    private void requireTeamPropagandist(Long teamId) {
        if (!hasTeamPropagandistPermission(teamId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅分队宣传员可维护分队头像或分队形象");
        }
    }

    private boolean hasTeamPropagandistPermission(Long teamId) {
        if (!authProperties.isEnabled()) {
            return true;
        }
        CurrentUser currentUser = UserContext.requireCurrentUser();
        return auditPermissionMapper.selectListByUserId(currentUser.getUserId()).stream()
            .filter(permission -> Integer.valueOf(TEAM_PROPAGANDA_AUDIT_LEVEL).equals(permission.getAuditLevel()))
            .anyMatch(permission -> permission.getTargetTeamId() == null
                || permission.getTargetTeamId().equals(teamId));
    }

    private void validateTeamRequest(TeamRequest request, Long excludeId) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分队参数不能为空");
        }
        if (!StringUtils.hasText(request.getTeamName())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分队名称不能为空");
        }
        Integer status = request.getStatus() == null ? DEFAULT_STATUS : request.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
        if (teamMapper.countByName(request.getTeamName().trim(), excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "分队名称已存在");
        }
        if (request.getInstructorId() != null) {
            requireInstructorUser(authMapper.selectAuthUserById(request.getInstructorId()));
        }
    }

    private void requireInstructorUser(AuthUserPO instructor) {
        if (instructor == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "驻县教师用户不存在");
        }
        if (!RoleCode.isTeacher(instructor.getRoleCode())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "驻县教师用户角色不正确");
        }
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, message);
        }
    }

    private int normalizePageNo(Integer pageNo) {
        return pageNo == null || pageNo < 1 ? DEFAULT_PAGE_NO : pageNo;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private String normalizeText(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return text.trim();
    }

    private String normalizeRoleCode(String roleCode) {
        String value = normalizeText(roleCode);
        return value == null ? null : value.toUpperCase();
    }
}
