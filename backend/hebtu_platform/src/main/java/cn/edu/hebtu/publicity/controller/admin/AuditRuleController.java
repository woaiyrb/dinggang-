package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.result.Result;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审核规则接口。
 */
@RestController
@RequestMapping("/admin/audit-rules")
public class AuditRuleController {

    @GetMapping
    public Result<Map<String, Object>> getAuditRules() {
        return Result.success(defaultRules());
    }

    @PutMapping
    public Result<Map<String, Object>> updateAuditRules(@RequestBody(required = false) Map<String, Object> ignored) {
        return Result.success(defaultRules());
    }

    private Map<String, Object> defaultRules() {
        return Map.of(
            "mode", "FIXED_TWO_STEP",
            "steps", List.of(
                Map.of("status", 1, "name", "驻县教师审核", "role_code", "TEACHER"),
                Map.of("status", 2, "name", "管理员终审", "role_code", "ADMIN")
            ),
            "approved_status", 8,
            "published_status", 9
        );
    }
}
