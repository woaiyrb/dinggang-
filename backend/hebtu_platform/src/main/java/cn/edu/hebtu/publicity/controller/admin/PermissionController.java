package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.PermissionVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPermissionAdminService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台权限接口。
 */
@RestController
@RequestMapping("/admin/permissions")
@RequiredArgsConstructor
public class PermissionController {

    private final IPermissionAdminService permissionAdminService;

    @GetMapping
    public Result<List<PermissionVO>> listPermissions() {
        return Result.success(permissionAdminService.listPermissions());
    }
}
