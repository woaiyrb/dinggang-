package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.enums.DataScope;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.PermissionMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.security.OperationPermissionCatalog;
import cn.edu.hebtu.publicity.service.PermissionService;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class PermissionServiceImpl implements PermissionService {
   private final AuthMapper authMapper;
   private final AuthProperties authProperties;
   private final PermissionMapper permissionMapper;

   public CurrentUser requireAuthenticated() {
      this.requireAuthenticationEnabled();
      return this.normalizeUser(UserContext.requireCurrentUser());
   }

   public void requireSystemAdmin() {
      if (!this.isSystemAdmin(this.requireAuthenticated().getRoleCode())) {
         throw new BusinessException(ResultCode.FORBIDDEN);
      }
   }

   public void requireAnyRole(String... roleCodes) {
      CurrentUser current = this.requireAuthenticated();
      if (roleCodes != null && roleCodes.length != 0) {
         if (!RoleCode.isAdmin(current.getRoleCode())) {
            if (roleCodes != null) {
               for(String required : roleCodes) {
                  if (required != null && (required.equals(current.getRoleCode()) || "ADMIN".equals(required) && "SYSTEM_ADMIN".equals(current.getRoleCode()))) {
                     return;
                  }
               }
            }

            throw new BusinessException(ResultCode.FORBIDDEN);
         }
      } else {
         throw new BusinessException(ResultCode.FORBIDDEN);
      }
   }

   public void requireAdmin() {
      if (!RoleCode.isAdmin(this.requireAuthenticated().getRoleCode())) {
         throw new BusinessException(ResultCode.FORBIDDEN);
      }
   }

   public void requirePermission(String permission) {
      CurrentUser current = this.requireAuthenticated();
      if (permission != null && OperationPermissionCatalog.ALL.contains(permission)) {
         if (OperationPermissionCatalog.SYSTEM_ONLY.contains(permission) && !this.isSystemAdmin(current.getRoleCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN);
         } else if (!this.isSystemAdmin(current.getRoleCode())) {
            if (!"category:view".equals(permission) || !RoleCode.exists(current.getRoleCode())) {
               if (!this.permissionMapper.hasEnabledPermission(current.getUserId(), permission)) {
                  throw new BusinessException(ResultCode.FORBIDDEN);
               }
            }
         }
      } else {
         throw new BusinessException(ResultCode.FORBIDDEN);
      }
   }

   private boolean isSystemAdmin(String code) {
      return "ADMIN".equals(code) || "SYSTEM_ADMIN".equals(code);
   }

   private void requireAuthenticationEnabled() {
      if (!this.authProperties.isEnabled()) {
         throw new BusinessException(ResultCode.FORBIDDEN, "未开启身份认证，拒绝管理操作");
      }
   }

   public DataScope resolveDataScope(CurrentUser currentUser) {
      this.requireAuthenticationEnabled();
      CurrentUser normalizedUser = this.normalizeUser(currentUser);
      if (normalizedUser != null && StringUtils.hasText(normalizedUser.getRoleCode())) {
         String roleCode = normalizedUser.getRoleCode();
         if (RoleCode.isAdmin(roleCode)) {
            return DataScope.ALL;
         } else {
            return RoleCode.isTeacher(roleCode) ? DataScope.TEAM : DataScope.SELF;
         }
      } else {
         return DataScope.SELF;
      }
   }

   public Long resolveScopeTeamId(CurrentUser currentUser) {
      this.requireAuthenticationEnabled();
      CurrentUser normalizedUser = this.normalizeUser(currentUser);
      DataScope dataScope = this.resolveDataScope(normalizedUser);
      return dataScope != DataScope.TEAM && dataScope != DataScope.SELF ? null : normalizedUser.getTeamId() == null ? -1L : normalizedUser.getTeamId();
   }

   public Long resolveScopeRegionId(CurrentUser currentUser) {
      this.requireAuthenticationEnabled();
      CurrentUser normalizedUser = this.normalizeUser(currentUser);
      DataScope dataScope = this.resolveDataScope(normalizedUser);
      return dataScope == DataScope.REGION ? normalizedUser.getRegionId() == null ? -1L : normalizedUser.getRegionId() : null;
   }

   private CurrentUser normalizeUser(CurrentUser currentUser) {
      if (currentUser != null && currentUser.getUserId() != null && currentUser.getUserId() > 0L) {
         AuthUserPO authUser = this.authMapper.selectAuthUserById(currentUser.getUserId());
         if (authUser != null && Integer.valueOf(1).equals(authUser.getUserStatus()) && Integer.valueOf(1).equals(authUser.getRoleStatus())) {
            return CurrentUser.builder().userId(authUser.getId()).username(authUser.getUsername()).roleCode(authUser.getRoleCode()).teamId(authUser.getTeamId()).regionId(authUser.getRegionId()).token(currentUser.getToken()).build();
         } else {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号或角色已停用，请联系管理员");
         }
      } else {
         throw new BusinessException(ResultCode.FORBIDDEN, "缺少有效的账号身份");
      }
   }

   @Generated
   public PermissionServiceImpl(final AuthMapper authMapper, final AuthProperties authProperties, final PermissionMapper permissionMapper) {
      this.authMapper = authMapper;
      this.authProperties = authProperties;
      this.permissionMapper = permissionMapper;
   }
}
