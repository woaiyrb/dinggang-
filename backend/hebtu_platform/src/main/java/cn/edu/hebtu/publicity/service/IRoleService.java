package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.RoleIdsRequest;
import cn.edu.hebtu.publicity.entity.dto.RoleRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.RoleVO;
import java.util.List;

/**
 * 角色管理服务。
 */
public interface IRoleService {

    PageVO<RoleVO> pageRoles(Integer pageNo, Integer pageSize);

    List<RoleVO> listRoles();

    Long createRole(RoleRequest request);

    void updateRole(Long roleId, RoleRequest request);

    void deleteRole(Long roleId);

    List<Long> listPermissionIds(Long roleId);

    void bindPermissions(Long roleId, RoleIdsRequest request);
}
