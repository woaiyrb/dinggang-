package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.PermissionVO;
import cn.edu.hebtu.publicity.mapper.PermissionMapper;
import cn.edu.hebtu.publicity.service.IPermissionAdminService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 后台权限查询服务实现。
 */
@Service
@RequiredArgsConstructor
public class PermissionAdminServiceImpl implements IPermissionAdminService {

    private final PermissionMapper permissionMapper;

    private final PermissionService permissionService;

    @Override
    public List<PermissionVO> listPermissions() {
        permissionService.requirePermission("permission:view");
        List<PermissionVO> permissions = permissionMapper.selectAll();
        Map<Long, PermissionVO> byId = new LinkedHashMap<>();
        List<PermissionVO> roots = new ArrayList<>();
        for (PermissionVO permission : permissions) {
            permission.setChildren(new ArrayList<>());
            byId.put(permission.getId(), permission);
        }
        for (PermissionVO permission : permissions) {
            PermissionVO parent = permission.getParentId() == null ? null : byId.get(permission.getParentId());
            if (parent == null) {
                roots.add(permission);
            } else {
                parent.getChildren().add(permission);
            }
        }
        return roots;
    }
}
