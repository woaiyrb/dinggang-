package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.PermissionVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PermissionMapper {
   @Select({"SELECT COUNT(*) > 0\nFROM sys_user u\nJOIN sys_role r ON r.id = u.role_id AND r.status = 1\nJOIN sys_role_permission rp ON rp.role_id = r.id\nJOIN sys_permission p ON p.id = rp.permission_id AND p.status = 1\nWHERE u.id = #{userId} AND u.status = 1\n  AND BINARY p.permission_code = BINARY #{permissionCode}\n"})
   boolean hasEnabledPermission(@Param("userId") Long userId, @Param("permissionCode") String permissionCode);

   @Select({"SELECT id,\n       permission_code AS permissionCode,\n       permission_name AS permissionName,\n       permission_type AS permissionType,\n       parent_id AS parentId,\n       path,\n       component,\n       icon,\n       sort_order AS sortOrder,\n       status\nFROM sys_permission\nORDER BY parent_id ASC, sort_order ASC, id ASC\n"})
   List<PermissionVO> selectAll();
}
