package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import java.util.Objects;
import lombok.Generated;
import org.springframework.stereotype.Service;

@Service
public class PdfAccessPolicy {
   private final AuthMapper authMapper;
   private final TeamMapper teamMapper;
   private final AuditPermissionMapper auditPermissionMapper;
   private final AuthProperties authProperties;

   public AuthUserPO requireActor() {
      if (!this.authProperties.isEnabled()) {
         throw new BusinessException(ResultCode.UNAUTHORIZED, "PDF authentication required");
      } else {
         Long id = (Long)UserContext.getCurrentUserId().orElse(null);
         AuthUserPO actor = id == null ? null : this.authMapper.selectAuthUserById(id);
         if (actor != null && Objects.equals(actor.getId(), id) && Integer.valueOf(1).equals(actor.getUserStatus()) && Integer.valueOf(1).equals(actor.getRoleStatus()) && actor.getRoleCode() != null) {
            return actor;
         } else {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "Active PDF user required");
         }
      }
   }

   public ReadScope readScope() {
      if (this.authProperties.isEnabled() && !UserContext.getCurrentUserId().isEmpty()) {
         AuthUserPO actor = this.requireActor();
         return new ReadScope(actor.getId(), this.isAdministrator(actor), RoleCode.isTeacher(actor.getRoleCode()), actor.getTeamId());
      } else {
         return PdfAccessPolicy.ReadScope.publishedOnly();
      }
   }

   public boolean isAdministrator(AuthUserPO actor) {
      return "ADMIN".equals(actor.getRoleCode()) || "SYSTEM_ADMIN".equals(actor.getRoleCode());
   }

   public void requireAdministrator() {
      if (!this.isAdministrator(this.requireActor())) {
         throw this.forbidden();
      }
   }

   public boolean canManage(AuthUserPO actor, Long uploaderId) {
      return this.isAdministrator(actor) || Objects.equals(actor.getId(), uploaderId);
   }

   public void requireManage(AuthUserPO actor, Long uploaderId) {
      if (!this.canManage(actor, uploaderId)) {
         throw this.forbidden();
      }
   }

   public void requireRead(Integer status, Long uploaderId, Long teamId) {
      if (!Integer.valueOf(1).equals(status)) {
         AuthUserPO actor = this.requireActor();
         if (!this.canManage(actor, uploaderId)) {
            SysTeam team = this.enabledTeam(teamId);
            if (team == null || !RoleCode.isTeacher(actor.getRoleCode()) || !Objects.equals(team.getInstructorId(), actor.getId()) && !Objects.equals(team.getId(), actor.getTeamId())) {
               if (!this.canAudit(actor, teamId)) {
                  throw this.forbidden();
               }
            }
         }
      }
   }

   public boolean canAudit(AuthUserPO actor, Long teamId) {
      return this.auditPermissionMapper.selectListByUserId(actor.getId()).stream().anyMatch((permission) -> Integer.valueOf(5).equals(permission.getAuditLevel()));
   }

   public void requireAudit(AuthUserPO actor, Long teamId) {
      if (!this.canAudit(actor, teamId)) {
         throw this.forbidden();
      }
   }

   private SysTeam enabledTeam(Long teamId) {
      if (teamId == null) {
         return null;
      } else {
         SysTeam team = this.teamMapper.selectById(teamId);
         return team != null && Integer.valueOf(1).equals(team.getStatus()) ? team : null;
      }
   }

   private BusinessException forbidden() {
      return new BusinessException(ResultCode.FORBIDDEN, "No permission for this PDF manual");
   }

   @Generated
   public PdfAccessPolicy(final AuthMapper authMapper, final TeamMapper teamMapper, final AuditPermissionMapper auditPermissionMapper, final AuthProperties authProperties) {
      this.authMapper = authMapper;
      this.teamMapper = teamMapper;
      this.auditPermissionMapper = auditPermissionMapper;
      this.authProperties = authProperties;
   }

   public static record ReadScope(Long userId, boolean administrator, boolean teacher, Long teamId) {
      public static ReadScope publishedOnly() {
         return new ReadScope((Long)null, false, false, (Long)null);
      }
   }
}
