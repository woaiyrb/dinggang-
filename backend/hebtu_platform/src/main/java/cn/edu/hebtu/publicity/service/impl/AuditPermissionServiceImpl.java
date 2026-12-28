package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IAuditPermissionService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditPermissionServiceImpl implements IAuditPermissionService {
   private final AuditPermissionMapper auditPermissionMapper;
   private final PermissionService permissionService;
   private final UserMapper userMapper;
   private final TeamMapper teamMapper;
   private final RoleMapper roleMapper;

   public List<AuditPermission> getPermissionsByUserId(Long userId) {
      CurrentUser actor = this.permissionService.requireAuthenticated();
      if (userId == null || !userId.equals(actor.getUserId())) {
         this.permissionService.requireSystemAdmin();
      }

      return this.auditPermissionMapper.selectListByUserId(userId);
   }

   public PageVO<AuditPermission> pagePermissions(Integer pageNo, Integer pageSize, Integer auditLevel, Long userId) {
      this.permissionService.requireSystemAdmin();
      int safePageNo = pageNo != null && pageNo >= 1 ? pageNo : 1;
      int safePageSize = pageSize != null && pageSize >= 1 ? Math.min(pageSize, 100) : 10;
      int offset = (safePageNo - 1) * safePageSize;
      List<AuditPermission> items = this.auditPermissionMapper.selectPage(userId, auditLevel, offset, safePageSize);
      long total = this.auditPermissionMapper.countPage(userId, auditLevel);
      return new PageVO<AuditPermission>(items, safePageNo, safePageSize, total);
   }

   @Transactional
   public boolean addPermission(AuditPermission permission) {
      this.requireSystemManagement();
      if (permission != null && permission.getAuditLevel() != null && permission.getAuditLevel() >= 1 && permission.getAuditLevel() <= 5) {
         SysUser user = permission.getUserId() == null ? null : this.userMapper.selectByIdForUpdate(permission.getUserId());
         if (user != null && Integer.valueOf(1).equals(user.getStatus())) {
            if (permission.getTargetTeamId() != null) {
               SysTeam team = this.teamMapper.selectById(permission.getTargetTeamId());
               if (team == null || !Integer.valueOf(1).equals(team.getStatus())) {
                  throw new BusinessException(ResultCode.BAD_REQUEST, "请选择启用的分队");
               }
            }

            return this.auditPermissionMapper.insert(permission) > 0;
         } else {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择启用的审核账号");
         }
      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "L0 为学生提交后的自动 AI 初审，仅可分配 L1 至 L5 人工审核权限");
      }
   }

   @Transactional
   public boolean deletePermission(Long id) {
      this.requireSystemManagement();
      if (id != null && id > 0L) {
         return this.auditPermissionMapper.deleteById(id) > 0;
      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "审核权限 ID 不能为空");
      }
   }

   private void requireSystemManagement() {
      this.permissionService.requireSystemAdmin();
      this.roleMapper.lockSystemRoles();
      if (this.roleMapper.selectActiveSystemAdminIdForUpdate(UserContext.requireCurrentUser().getUserId()) == null) {
         throw new BusinessException(ResultCode.FORBIDDEN, "Current system administrator required");
      }
   }

   @Generated
   public AuditPermissionServiceImpl(final AuditPermissionMapper auditPermissionMapper, final PermissionService permissionService, final UserMapper userMapper, final TeamMapper teamMapper, final RoleMapper roleMapper) {
      this.auditPermissionMapper = auditPermissionMapper;
      this.permissionService = permissionService;
      this.userMapper = userMapper;
      this.teamMapper = teamMapper;
      this.roleMapper = roleMapper;
   }
}
