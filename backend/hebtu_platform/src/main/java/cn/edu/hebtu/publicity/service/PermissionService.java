package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.entity.enums.DataScope;

public interface PermissionService {
   CurrentUser requireAuthenticated();

   void requireSystemAdmin();

   void requireAnyRole(String... roleCodes);

   void requireAdmin();

   void requirePermission(String permission);

   DataScope resolveDataScope(CurrentUser currentUser);

   Long resolveScopeTeamId(CurrentUser currentUser);

   Long resolveScopeRegionId(CurrentUser currentUser);
}
