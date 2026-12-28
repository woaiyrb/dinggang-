package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.RoleIdsRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.dto.UserProfileUpdateRequest;
import cn.edu.hebtu.publicity.entity.dto.UserRequest;
import cn.edu.hebtu.publicity.entity.enums.DataScope;
import cn.edu.hebtu.publicity.entity.pojo.SysRole;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.RegionMapper;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IUserService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.Generated;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserServiceImpl implements IUserService {
   private static final int DEFAULT_STATUS = 1;
   private static final int DEFAULT_PAGE_NO = 1;
   private static final int DEFAULT_PAGE_SIZE = 10;
   private static final int MAX_PAGE_SIZE = 100;
   private final UserMapper userMapper;
   private final RoleMapper roleMapper;
   private final TeamMapper teamMapper;
   private final RegionMapper regionMapper;
   private final PermissionService permissionService;
   private final BCryptPasswordEncoder passwordEncoder;

   public PageVO<UserVO> pageUsers(Integer pageNo, Integer pageSize, String keyword, Long teamId, String roleCode, Integer status) {
      this.permissionService.requireSystemAdmin();
      int safePageNo = this.normalizePageNo(pageNo);
      int safePageSize = this.normalizePageSize(pageSize);
      int offset = (safePageNo - 1) * safePageSize;
      CurrentUser currentUser = (CurrentUser)UserContext.getCurrentUser().orElse(null);
      Long scopeTeamId = this.permissionService.resolveScopeTeamId(currentUser);
      Long scopeRegionId = this.permissionService.resolveScopeRegionId(currentUser);
      String cleanKeyword = this.normalizeText(keyword);
      String cleanRoleCode = this.normalizeText(roleCode);
      List<UserVO> users = this.userMapper.selectPage(cleanKeyword, teamId, cleanRoleCode, this.normalizeOptionalStatus(status), scopeTeamId, scopeRegionId, offset, safePageSize);
      users.forEach(this::fillRoleIds);
      long total = this.userMapper.countPage(cleanKeyword, teamId, cleanRoleCode, this.normalizeOptionalStatus(status), scopeTeamId, scopeRegionId);
      return new PageVO<UserVO>(users, safePageNo, safePageSize, total);
   }

   public UserVO getUser(Long userId) {
      this.permissionService.requireSystemAdmin();
      this.requireId(userId, "用户 ID 不能为空");
      UserVO user = this.userMapper.selectUserVoById(userId);
      if (user == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
      } else {
         this.requireUserVisible(user);
         this.fillRoleIds(user);
         return user;
      }
   }

   public UserVO getCurrentProfile() {
      Long userId = UserContext.requireCurrentUser().getUserId();
      this.requireId(userId, "User ID cannot be empty");
      UserVO user = this.userMapper.selectUserVoById(userId);
      if (user == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "User does not exist");
      } else {
         this.requireUserVisible(user);
         this.fillRoleIds(user);
         return user;
      }
   }

   public UserVO getPublicProfile(Long userId) {
      this.requireId(userId, "User ID cannot be empty");
      UserVO user = this.userMapper.selectUserVoById(userId);
      if (user != null && !Integer.valueOf(0).equals(user.getStatus())) {
         user.setPhone((String)null);
         user.setRoleIds((List)null);
         return user;
      } else {
         throw new BusinessException(ResultCode.NOT_FOUND, "User does not exist");
      }
   }
    public void updateCurrentProfile(UserProfileUpdateRequest request) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        requireId(userId, "用户 ID 不能为空");
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户资料不能为空");
        }
        if (!request.isAvatarUrlPresent() && !request.isPhonePresent()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请提供要修改的资料");
        }
        String cleanAvatarUrl = request.isAvatarUrlPresent() ? normalizeText(request.getAvatarUrl()) : null;
        String cleanPhone = request.isPhonePresent() ? normalizeText(request.getPhone()) : null;
        if (request.isPhonePresent() && cleanPhone != null && userMapper.countByPhone(cleanPhone, userId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "手机号已存在");
        }
        if (userMapper.updateCurrentProfile(userId, cleanAvatarUrl, request.isAvatarUrlPresent(),
                cleanPhone, request.isPhonePresent()) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
    }

   public void updateCurrentAvatar(String avatarUrl) {
      Long userId = UserContext.requireCurrentUser().getUserId();
      this.requireId(userId, "用户 ID 不能为空");
      String cleanAvatarUrl = this.normalizeText(avatarUrl);
      if (!StringUtils.hasText(cleanAvatarUrl)) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "头像地址不能为空");
      } else if (this.userMapper.updateAvatarUrl(userId, cleanAvatarUrl) == 0) {
         throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
      }
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public Long createUser(UserRequest request) {
      this.requireSystemManagement();
      this.validateUserRequest(request, true, (Long)null);
      SysUser user = this.buildUser((Long)null, request);
      user.setPassword(this.passwordEncoder.encode(PasswordPolicy.validate(request.getPassword())));
      this.userMapper.insert(user);
      this.bindRoles(user.getId(), List.of(user.getRoleId()));
      return user.getId();
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void updateUser(Long userId, UserRequest request) {
      this.requireSystemManagement();
      this.requireId(userId, "用户 ID 不能为空");
      SysUser existingUser = this.userMapper.selectByIdForUpdate(userId);
      if (existingUser == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
      } else {
         this.requireUserVisible(existingUser);
         this.validateUserRequest(request, false, userId);
         SysUser user = this.buildUser(userId, request);
         if (StringUtils.hasText(request.getPassword())) {
            user.setPassword(this.passwordEncoder.encode(PasswordPolicy.validate(request.getPassword())));
         }

         this.userMapper.update(user);
         this.bindRoles(userId, List.of(user.getRoleId()));
      }
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void updateStatus(Long userId, StatusRequest request) {
      this.requireSystemManagement();
      this.requireId(userId, "用户 ID 不能为空");
      Integer status = request == null ? null : request.getStatus();
      this.validateStatus(status);
      SysUser existingUser = this.userMapper.selectByIdForUpdate(userId);
      if (existingUser == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
      } else {
         this.requireUserVisible(existingUser);
         if (this.userMapper.updateStatus(userId, status) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
         }
      }
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void bindRoles(Long userId, RoleIdsRequest request) {
      this.requireSystemManagement();
      this.requireId(userId, "用户 ID 不能为空");
      SysUser existingUser = this.userMapper.selectByIdForUpdate(userId);
      if (existingUser == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
      } else {
         this.requireUserVisible(existingUser);
         if (request != null && request.getRoleIds() != null && !request.getRoleIds().isEmpty()) {
            List<Long> normalized = this.normalizeRoleIds(request.getRoleIds());
            this.bindRoles(userId, normalized);
         } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "角色不能为空");
         }
      }
   }

   private void bindRoles(Long userId, List<Long> roleIds) {
      List<Long> normalizedRoleIds = this.normalizeRoleIds(roleIds);
      Long primaryRoleId = (Long)normalizedRoleIds.get(0);
      this.userMapper.updatePrimaryRole(userId, primaryRoleId);
      this.userMapper.deleteUserRoles(userId);

      for(Long roleId : normalizedRoleIds) {
         this.userMapper.insertUserRole(userId, roleId);
      }

   }

   private List<Long> normalizeRoleIds(List<Long> roleIds) {
      Set<Long> uniqueRoleIds = new LinkedHashSet(roleIds);
      List<Long> normalizedRoleIds = new ArrayList();

      for(Long roleId : uniqueRoleIds) {
         this.requireId(roleId, "角色 ID 不能为空");
         SysRole role = this.roleMapper.selectByIdForUpdate(roleId);
         if (role == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "角色不存在");
         }

         normalizedRoleIds.add(roleId);
      }

      if (normalizedRoleIds.isEmpty()) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "角色不能为空");
      } else {
         return normalizedRoleIds;
      }
   }

   private void requireSystemManagement() {
      this.permissionService.requireSystemAdmin();
      this.roleMapper.lockSystemRoles();
      Long currentId = UserContext.requireCurrentUser().getUserId();
      if (this.roleMapper.selectActiveSystemAdminIdForUpdate(currentId) == null) {
         throw new BusinessException(ResultCode.FORBIDDEN, "Current system administrator required");
      }
   }

   private void fillRoleIds(UserVO user) {
      if (user != null && user.getId() != null) {
         user.setRoleIds(this.userMapper.selectRoleIds(user.getId()));
      }

   }

   private void requireUserVisible(UserVO user) {
      if (user != null) {
         CurrentUser currentUser = (CurrentUser)UserContext.getCurrentUser().orElse(null);
         DataScope dataScope = this.permissionService.resolveDataScope(currentUser);
         if (dataScope != DataScope.ALL) {
            if (dataScope != DataScope.REGION || currentUser == null || currentUser.getRegionId() == null || !currentUser.getRegionId().equals(user.getRegionId())) {
               if (dataScope != DataScope.TEAM || currentUser == null || currentUser.getTeamId() == null || !currentUser.getTeamId().equals(user.getTeamId())) {
                  if (dataScope != DataScope.SELF || currentUser == null || currentUser.getUserId() == null || !currentUser.getUserId().equals(user.getId())) {
                     throw new BusinessException(ResultCode.FORBIDDEN);
                  }
               }
            }
         }
      }
   }

   private void requireUserVisible(SysUser user) {
      if (user != null) {
         UserVO userVO = this.userMapper.selectUserVoById(user.getId());
         this.requireUserVisible(userVO);
      }
   }

   private SysUser buildUser(Long userId, UserRequest request) {
      SysUser user = new SysUser();
      user.setId(userId);
      user.setUsername(request.getUsername().trim());
      user.setNickname(request.getNickname().trim());
      user.setAvatarUrl(this.normalizeText(request.getAvatarUrl()));
      user.setPhone(this.normalizeText(request.getPhone()));
      user.setRoleId(request.getRoleId());
      user.setTeamId(request.getTeamId());
      user.setRegionId(this.resolveRegionId(request));
      user.setStatus(request.getStatus() == null ? 1 : request.getStatus());
      return user;
   }

   private Long resolveRegionId(UserRequest request) {
      if (request.getRegionId() != null) {
         if (this.regionMapper.selectById(request.getRegionId()) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "区域不存在");
         } else {
            return request.getRegionId();
         }
      } else if (request.getTeamId() == null) {
         return null;
      } else {
         SysTeam team = this.teamMapper.selectById(request.getTeamId());
         if (team == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分队不存在");
         } else {
            return team.getRegionId();
         }
      }
   }

    private void validateUserRequest(UserRequest request, boolean create, Long excludeId) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户参数不能为空");
        }
        if (!StringUtils.hasText(request.getUsername())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户名不能为空");
        }
        if (!StringUtils.hasText(request.getNickname())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "昵称不能为空");
        }
        requireId(request.getRoleId(), "角色不能为空");
        if (roleMapper.selectByIdForUpdate(request.getRoleId()) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "角色不存在");
        }
        if (request.getTeamId() != null && teamMapper.selectById(request.getTeamId()) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分队不存在");
        }
        validateStatus(request.getStatus() == null ? DEFAULT_STATUS : request.getStatus());
        if (userMapper.countByUsername(request.getUsername().trim(), excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        String phone = normalizeText(request.getPhone());
        if (phone != null && userMapper.countByPhone(phone, excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "手机号已存在");
        }
    }

   private void validateStatus(Integer status) {
      if (status == null || status != 0 && status != 1) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
      }
   }

   private Integer normalizeOptionalStatus(Integer status) {
      if (status == null) {
         return null;
      } else {
         this.validateStatus(status);
         return status;
      }
   }

   private void requireId(Long id, String message) {
      if (id == null || id <= 0L) {
         throw new BusinessException(ResultCode.BAD_REQUEST, message);
      }
   }

   private int normalizePageNo(Integer pageNo) {
      return pageNo != null && pageNo >= 1 ? pageNo : 1;
   }

   private int normalizePageSize(Integer pageSize) {
      return pageSize != null && pageSize >= 1 ? Math.min(pageSize, 100) : 10;
   }

   private String normalizeText(String text) {
      return !StringUtils.hasText(text) ? null : text.trim();
   }

   @Generated
   public UserServiceImpl(final UserMapper userMapper, final RoleMapper roleMapper, final TeamMapper teamMapper, final RegionMapper regionMapper, final PermissionService permissionService, final BCryptPasswordEncoder passwordEncoder) {
      this.userMapper = userMapper;
      this.roleMapper = roleMapper;
      this.teamMapper = teamMapper;
      this.regionMapper = regionMapper;
      this.permissionService = permissionService;
      this.passwordEncoder = passwordEncoder;
   }
}
