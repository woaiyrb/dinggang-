package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.SysRole;
import cn.edu.hebtu.publicity.entity.vo.PermissionVO;
import cn.edu.hebtu.publicity.entity.vo.RoleVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface RoleMapper {
   @Select({"SELECT id FROM sys_role WHERE BINARY role_code IN ('ADMIN', 'SYSTEM_ADMIN') ORDER BY id FOR UPDATE"})
   List<Long> lockSystemRoles();

   @Select({"SELECT u.id FROM sys_user u JOIN sys_role r ON r.id = u.role_id\nWHERE u.id = #{userId} AND u.status = 1 AND r.status = 1\n  AND BINARY r.role_code IN ('ADMIN', 'SYSTEM_ADMIN') LIMIT 1 FOR UPDATE\n"})
   Long selectActiveSystemAdminIdForUpdate(@Param("userId") Long userId);

   @Select({"SELECT id, role_code, role_name, role_level, description, default_route, sort_order, status\nFROM sys_role WHERE id = #{id} LIMIT 1 FOR UPDATE\n"})
   SysRole selectByIdForUpdate(@Param("id") Long id);

   @Select({"SELECT id, permission_code AS permissionCode, status\nFROM sys_permission WHERE id = #{id} LIMIT 1 FOR UPDATE\n"})
   PermissionVO selectPermissionForUpdate(@Param("id") Long id);

   @Select({"SELECT id, role_code AS roleCode, role_name AS roleName,\n       role_level AS roleLevel, description, default_route AS defaultRoute,\n       sort_order AS sortOrder, status\nFROM sys_role\nORDER BY sort_order ASC, id ASC\nLIMIT #{offset}, #{pageSize}\n"})
   List<RoleVO> selectPage(@Param("offset") int offset, @Param("pageSize") int pageSize);

   @Select({"SELECT COUNT(1) FROM sys_role"})
   long countPage();

   @Select({"SELECT id, role_code AS roleCode, role_name AS roleName,\n       role_level AS roleLevel, description, default_route AS defaultRoute,\n       sort_order AS sortOrder, status\nFROM sys_role\nORDER BY sort_order ASC, id ASC\n"})
   List<RoleVO> selectAll();

   @Select({"SELECT id, role_code, role_name, role_level, description,\n       default_route, sort_order, status\nFROM sys_role\nWHERE id = #{id}\nLIMIT 1\n"})
   SysRole selectById(@Param("id") Long id);

   @Select({"SELECT id, role_code, role_name, role_level, description,\n       default_route, sort_order, status\nFROM sys_role\nWHERE role_code = #{roleCode}\nLIMIT 1\n"})
   SysRole selectByCode(@Param("roleCode") String roleCode);

   @Insert({"INSERT INTO sys_role (\n    role_code, role_name, role_level, description,\n    default_route, sort_order, status\n) VALUES (\n    #{role.roleCode}, #{role.roleName}, #{role.roleLevel}, #{role.description},\n    #{role.defaultRoute}, #{role.sortOrder}, #{role.status}\n)\n"})
   @Options(
      useGeneratedKeys = true,
      keyProperty = "role.id"
   )
   int insert(@Param("role") SysRole role);

   @Update({"UPDATE sys_role\nSET role_code = #{role.roleCode},\n    role_name = #{role.roleName},\n    role_level = #{role.roleLevel},\n    description = #{role.description},\n    default_route = #{role.defaultRoute},\n    sort_order = #{role.sortOrder},\n    status = #{role.status}\nWHERE id = #{role.id}\n"})
   int update(@Param("role") SysRole role);

   @Update({"UPDATE sys_role\nSET status = 0\nWHERE id = #{id}\n"})
   int disable(@Param("id") Long id);

   @Select({"SELECT COUNT(1)\nFROM sys_user\nWHERE role_id = #{roleId}\n"})
   int countPrimaryUsers(@Param("roleId") Long roleId);

   @Select({"SELECT id FROM sys_user WHERE role_id = #{roleId} ORDER BY id FOR UPDATE"})
   List<Long> selectPrimaryUserIdsForUpdate(@Param("roleId") Long roleId);

   @Select({"SELECT COUNT(1)\nFROM sys_role\nWHERE role_code = #{roleCode}\n  AND (#{excludeId} IS NULL OR id <> #{excludeId})\n"})
   int countByCode(@Param("roleCode") String roleCode, @Param("excludeId") Long excludeId);

   @Select({"SELECT permission_id\nFROM sys_role_permission\nWHERE role_id = #{roleId}\nORDER BY permission_id ASC\n"})
   List<Long> selectPermissionIds(@Param("roleId") Long roleId);

   @Delete({"DELETE FROM sys_role_permission WHERE role_id = #{roleId}"})
   int deleteRolePermissions(@Param("roleId") Long roleId);

   @Insert({"INSERT IGNORE INTO sys_role_permission (role_id, permission_id)\nVALUES (#{roleId}, #{permissionId})\n"})
   int insertRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);

   @Select({"SELECT COUNT(1) FROM sys_permission WHERE id = #{permissionId}"})
   int countPermissionById(@Param("permissionId") Long permissionId);
}
