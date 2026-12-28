package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ArticlePublishRequest;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IArticlePublishService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台稿件管理与发布接口。
 */
@RestController
@RequestMapping("/admin/articles")
@RequiredArgsConstructor
@Validated
public class AdminArticlePublishController {

    private final IArticlePublishService articlePublishService;

    /**
     * 管理端分页查询稿件列表。
     */
    @GetMapping
    public Result<PageVO<AuditArticleVO>> listArticles(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "team_id", required = false) Long teamId,
            @RequestParam(name = "category_id", required = false) Long categoryId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "start_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(name = "end_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.success(articlePublishService.listArticles(
                pageNo,
                pageSize,
                status,
                teamId,
                categoryId,
                keyword,
                startDate,
                endDate
        ));
    }

    /**
     * 管理端查询稿件详情。
     */
    @GetMapping("/{article_id}")
    public Result<AuditArticleVO> getArticleDetail(@PathVariable("article_id") Long articleId) {
        return Result.success(articlePublishService.getArticleDetail(articleId));
    }

    /**
     * 人工发布稿件。
     */
    @PostMapping("/{article_id}/publish")
    public Result<Void> publishArticle(@PathVariable("article_id") Long articleId,
                                       @RequestBody ArticlePublishRequest request) {
        Long publisherId = UserContext.requireCurrentUser().getUserId();
        articlePublishService.publishArticle(articleId, publisherId, request);
        return Result.success();
    }

    /**
     * 管理员删除稿件（支持删除已发布稿件）。
     */
    @DeleteMapping("/{article_id}")
    public Result<Void> deleteArticle(@PathVariable("article_id") Long articleId) {
        Long operatorId = UserContext.requireCurrentUser().getUserId();
        articlePublishService.deleteArticle(articleId, operatorId);
        return Result.success();
    }

    @PostMapping("/{article_id}/delete")
    public Result<Void> deleteArticleViaPost(@PathVariable("article_id") Long articleId) {
        return deleteArticle(articleId);
    }
}
