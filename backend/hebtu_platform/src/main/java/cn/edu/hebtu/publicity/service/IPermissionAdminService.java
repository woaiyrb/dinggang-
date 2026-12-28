package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.PermissionVO;
import java.util.List;

/**
 * 后台权限查询服务。
 */
public interface IPermissionAdminService {

    List<PermissionVO> listPermissions();
}
