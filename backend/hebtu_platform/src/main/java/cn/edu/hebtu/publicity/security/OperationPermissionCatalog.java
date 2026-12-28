package cn.edu.hebtu.publicity.security;

import java.util.Set;

public final class OperationPermissionCatalog {
   public static final Set<String> ALL = Set.of("attachment:upload", "backup:delete", "backup:export", "backup:view", "category:create", "category:delete", "category:update", "category:view", "dashboard:view", "directory:view", "export:articles", "export:audits", "operation_log:view", "permission:view", "region:create", "region:delete", "region:update", "region:view", "role:assign_permission", "role:create", "role:delete", "role:update", "role:view", "sensitive_word:create", "sensitive_word:delete", "sensitive_word:update", "sensitive_word:view", "setting:update", "setting:view");
   public static final Set<String> SYSTEM_ONLY = Set.of("backup:delete", "backup:export", "backup:view", "export:articles", "export:audits", "operation_log:view", "permission:view", "role:assign_permission", "role:create", "role:delete", "role:update", "role:view", "setting:update", "setting:view");

   private OperationPermissionCatalog() {
   }
}
