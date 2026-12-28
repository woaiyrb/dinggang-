package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.AuditProcessRequest;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IArticleAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台稿件审核接口。
 */
@RestController
@RequestMapping("/admin/audits")
@RequiredArgsConstructor
@Validated
public class AdminArticleAuditController {

    private final IArticleAuditService articleAuditService;

    /**
     * 查询待审核稿件列表。
     */
    @GetMapping("/todos")
    public Result<PageVO<AuditArticleVO>> listTodos(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "team_id", required = false) Long teamId,
            @RequestParam(name = "category_id", required = false) Long categoryId) {
        return Result.success(articleAuditService.listTodos(pageNo, pageSize, status, teamId, categoryId));
    }

    /**
     * 查询审核记录。
     */
    @GetMapping("/records")
    public Result<PageVO<AuditRecordVO>> listRecords(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "article_id", required = false) Long articleId) {
        return Result.success(articleAuditService.listRecords(pageNo, pageSize, articleId));
    }

    /**
     * 处理稿件审核。
     */
    @PostMapping("/process")
    public Result<Void> processAudit(@RequestBody AuditProcessRequest request) {
        articleAuditService.processAudit(request);
        return Result.success();
    }
}
