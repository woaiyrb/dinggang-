package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.RoleIdsRequest;
import cn.edu.hebtu.publicity.entity.dto.RoleRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.RoleVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IRoleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端角色接口。
 */
@RestController
@RequestMapping("/admin/roles")
@RequiredArgsConstructor
@Validated
public class RoleController {

    private final IRoleService roleService;

    @GetMapping
    public Result<PageVO<RoleVO>> pageRoles(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        return Result.success(roleService.pageRoles(pageNo, pageSize));
    }

    @PostMapping
    public Result<IdResponseVO> createRole(@RequestBody RoleRequest request) {
        return Result.success(new IdResponseVO(roleService.createRole(request)));
    }

    @PatchMapping("/{role_id}")
    public Result<Void> updateRole(
        @PathVariable("role_id") Long roleId,
        @RequestBody RoleRequest request
    ) {
        roleService.updateRole(roleId, request);
        return Result.success();
    }

    @PostMapping("/{role_id}/update")
    public Result<Void> updateRoleViaPost(
        @PathVariable("role_id") Long roleId,
        @RequestBody RoleRequest request
    ) {
        return updateRole(roleId, request);
    }

    @DeleteMapping("/{role_id}")
    public Result<Void> deleteRole(@PathVariable("role_id") Long roleId) {
        roleService.deleteRole(roleId);
        return Result.success();
    }

    @PostMapping("/{role_id}/delete")
    public Result<Void> deleteRoleViaPost(@PathVariable("role_id") Long roleId) {
        return deleteRole(roleId);
    }

    @GetMapping("/{role_id}/permissions")
    public Result<List<Long>> listPermissionIds(@PathVariable("role_id") Long roleId) {
        return Result.success(roleService.listPermissionIds(roleId));
    }

    @PutMapping("/{role_id}/permissions")
    public Result<Void> bindPermissions(
        @PathVariable("role_id") Long roleId,
        @RequestBody RoleIdsRequest request
    ) {
        roleService.bindPermissions(roleId, request);
        return Result.success();
    }

    @PostMapping("/{role_id}/permissions/update")
    public Result<Void> bindPermissionsViaPost(
        @PathVariable("role_id") Long roleId,
        @RequestBody RoleIdsRequest request
    ) {
        return bindPermissions(roleId, request);
    }
}
