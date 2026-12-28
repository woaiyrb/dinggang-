package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IAuditPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/audit-permissions")
@RequiredArgsConstructor
public class AuditPermissionController {
    
    private final IAuditPermissionService auditPermissionService;

    @GetMapping
    public Result<List<AuditPermission>> list(@RequestParam(value = "user_id", required = false) Long userId) {
        return Result.success(auditPermissionService.getPermissionsByUserId(userId));
    }

    @GetMapping("/page")
    public Result<PageVO<AuditPermission>> page(
            @RequestParam(value = "page_no", required = false) Integer pageNo,
            @RequestParam(value = "page_size", required = false) Integer pageSize,
            @RequestParam(value = "audit_level", required = false) Integer auditLevel,
            @RequestParam(value = "user_id", required = false) Long userId) {
        return Result.success(auditPermissionService.pagePermissions(pageNo, pageSize, auditLevel, userId));
    }

    @PostMapping
    public Result<Boolean> add(@RequestBody AuditPermission permission) {
        return Result.success(auditPermissionService.addPermission(permission));
    }

    @DeleteMapping("/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        return Result.success(auditPermissionService.deletePermission(id));
    }

    @PostMapping("/{id}/delete")
    public Result<Boolean> deleteViaPost(@PathVariable Long id) {
        return delete(id);
    }
}
