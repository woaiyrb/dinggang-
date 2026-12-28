package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.RoleIdsRequest;
import cn.edu.hebtu.publicity.entity.dto.RoleRequest;
import cn.edu.hebtu.publicity.entity.pojo.SysRole;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PermissionVO;
import cn.edu.hebtu.publicity.entity.vo.RoleVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IRoleService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RoleServiceImpl implements IRoleService {
   private static final int DEFAULT_STATUS = 1;
   private static final int DEFAULT_SORT_ORDER = 100;
   private static final int DEFAULT_PAGE_NO = 1;
   private static final int DEFAULT_PAGE_SIZE = 10;
   private static final int MAX_PAGE_SIZE = 100;
   private final RoleMapper roleMapper;
   private final PermissionService permissionService;

   public PageVO<RoleVO> pageRoles(Integer pageNo, Integer pageSize) {
      this.permissionService.requirePermission("role:view");
      this.permissionService.requireSystemAdmin();
      int safePageNo = this.normalizePageNo(pageNo);
      int safePageSize = this.normalizePageSize(pageSize);
      int offset = (safePageNo - 1) * safePageSize;
      return new PageVO<RoleVO>(this.roleMapper.selectPage(offset, safePageSize), safePageNo, safePageSize, this.roleMapper.countPage());
   }

   public List<RoleVO> listRoles() {
      this.permissionService.requirePermission("role:view");
      this.permissionService.requireSystemAdmin();
      return this.roleMapper.selectAll();
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public Long createRole(RoleRequest request) {
      this.requireSystemManagement("role:create");
      this.validateRoleRequest(request, (Long)null);
      SysRole role = this.buildRole((Long)null, request);
      this.roleMapper.insert(role);
      return role.getId();
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void updateRole(Long roleId, RoleRequest request) {
      this.requireSystemManagement("role:update");
      this.requireId(roleId, "角色 ID 不能为空");
      SysRole existing = this.roleMapper.selectByIdForUpdate(roleId);
      if (existing == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
      } else {
         this.validateRoleRequest(request, roleId);
         this.roleMapper.update(this.buildRole(roleId, request));
      }
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void deleteRole(Long roleId) {
      this.requireSystemManagement("role:delete");
      this.requireId(roleId, "角色 ID 不能为空");
      if (this.roleMapper.selectByIdForUpdate(roleId) == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
      } else if (!this.roleMapper.selectPrimaryUserIdsForUpdate(roleId).isEmpty()) {
         throw new BusinessException(ResultCode.CONFLICT, "角色已被用户使用，不能删除");
      } else {
         this.roleMapper.disable(roleId);
      }
   }

   public List<Long> listPermissionIds(Long roleId) {
      this.permissionService.requirePermission("role:view");
      this.permissionService.requireSystemAdmin();
      this.requireId(roleId, "角色 ID 不能为空");
      if (this.roleMapper.selectById(roleId) == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
      } else {
         return this.roleMapper.selectPermissionIds(roleId);
      }
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void bindPermissions(Long roleId, RoleIdsRequest request) {
      this.requireSystemManagement("role:assign_permission");
      this.requireId(roleId, "角色 ID 不能为空");
      SysRole role = this.roleMapper.selectByIdForUpdate(roleId);
      if (role == null) {
         throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
      } else {
         List<Long> permissionIds = request == null ? null : request.getPermissionIds();
         if (permissionIds == null && request != null) {
            permissionIds = request.getRoleIds();
         }

         if (permissionIds == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "权限 ID 列表不能为空");
         } else {
            List<Long> normalized = permissionIds.stream().distinct().toList();

            for(Long permissionId : normalized) {
               this.requireId(permissionId, "权限 ID 不能为空");
               PermissionVO permission = this.roleMapper.selectPermissionForUpdate(permissionId);
               if (permission == null) {
                  throw new BusinessException(ResultCode.BAD_REQUEST, "权限不存在");
               }
            }

            this.roleMapper.deleteRolePermissions(roleId);

            for(Long permissionId : normalized) {
               this.roleMapper.insertRolePermission(roleId, permissionId);
            }

         }
      }
   }

   private void requireSystemManagement(String operation) {
      this.permissionService.requirePermission(operation);
      this.permissionService.requireSystemAdmin();
      this.roleMapper.lockSystemRoles();
      Long userId = UserContext.requireCurrentUser().getUserId();
      if (this.roleMapper.selectActiveSystemAdminIdForUpdate(userId) == null) {
         throw new BusinessException(ResultCode.FORBIDDEN, "Current system operation permission required");
      }
   }

   private SysRole buildRole(Long roleId, RoleRequest request) {
      SysRole role = new SysRole();
      role.setId(roleId);
      role.setRoleCode(request.getRoleCode().trim());
      role.setRoleName(request.getRoleName().trim());
      role.setRoleLevel(request.getRoleLevel() == null ? 100 : request.getRoleLevel());
      role.setDescription(this.normalizeText(request.getDescription()));
      role.setDefaultRoute(this.resolveDefaultRoute(role.getRoleCode()));
      role.setSortOrder(100);
      role.setStatus(request.getStatus() == null ? 1 : request.getStatus());
      return role;
   }

   private void validateRoleRequest(RoleRequest request, Long excludeId) {
      if (request == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "角色参数不能为空");
      } else if (!StringUtils.hasText(request.getRoleCode())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "角色编码不能为空");
      } else if (!StringUtils.hasText(request.getRoleName())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "角色名称不能为空");
      } else {
         Integer status = request.getStatus() == null ? 1 : request.getStatus();
         if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
         } else if (this.roleMapper.countByCode(request.getRoleCode().trim(), excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "角色编码已存在");
         }
      }
   }

   private String resolveDefaultRoute(String roleCode) {
      return !"INTERN".equals(roleCode) && !"STUDENT".equals(roleCode) ? "/admin/dashboard" : "/user/home";
   }

   private void requireId(Long id, String message) {
      if (id == null || id <= 0L) {
         throw new BusinessException(ResultCode.BAD_REQUEST, message);
      }
   }

   private String normalizeText(String text) {
      return !StringUtils.hasText(text) ? null : text.trim();
   }

   private int normalizePageNo(Integer pageNo) {
      return pageNo != null && pageNo >= 1 ? pageNo : 1;
   }

   private int normalizePageSize(Integer pageSize) {
      return pageSize != null && pageSize >= 1 ? Math.min(pageSize, 100) : 10;
   }

   @Generated
   public RoleServiceImpl(final RoleMapper roleMapper, final PermissionService permissionService) {
      this.roleMapper = roleMapper;
      this.permissionService = permissionService;
   }
}
