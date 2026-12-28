package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import java.util.List;

public interface IAuditPermissionService {
    List<AuditPermission> getPermissionsByUserId(Long userId);
    PageVO<AuditPermission> pagePermissions(Integer pageNo, Integer pageSize, Integer auditLevel, Long userId);
    boolean addPermission(AuditPermission permission);
    boolean deletePermission(Long id);
}
