package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ArticleSaveRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleVO;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ArticleService;
import cn.edu.hebtu.publicity.service.IArticleAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序投稿接口。
 */
@RestController
@RequestMapping("/mini")
@RequiredArgsConstructor
public class MiniArticleController {

    private final ArticleService articleService;
    private final IArticleAuditService articleAuditService;

    @PostMapping("/articles")
    public Result<IdResponseVO> saveArticle(@RequestBody ArticleSaveRequest request) {
        return Result.success(new IdResponseVO(articleService.saveArticle(request)));
    }

    @PatchMapping("/articles/{article_id}")
    public Result<Void> updateArticle(
        @PathVariable("article_id") Long articleId,
        @RequestBody ArticleSaveRequest request
    ) {
        articleService.updateArticle(articleId, request);
        return Result.success();
    }

    @PostMapping("/articles/{article_id}/submit")
    public Result<Void> submitArticle(@PathVariable("article_id") Long articleId) {
        articleService.submitArticle(articleId);
        return Result.success();
    }

    @GetMapping("/articles/mine")
    public Result<PageVO<ArticleVO>> listMineArticles(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "status", required = false) Integer status
    ) {
        return Result.success(articleService.listMineArticles(pageNo, pageSize, status, null, null, null, null));
    }

    @GetMapping("/drafts")
    public Result<PageVO<ArticleVO>> listDrafts(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        return Result.success(articleService.listDrafts(pageNo, pageSize));
    }

    @DeleteMapping("/drafts/{article_id}")
    public Result<Void> deleteDraft(@PathVariable("article_id") Long articleId) {
        articleService.deleteDraft(articleId);
        return Result.success();
    }

    @DeleteMapping("/articles/{article_id}")
    public Result<Void> deleteMineArticle(@PathVariable("article_id") Long articleId) {
        articleService.deleteMineArticle(articleId);
        return Result.success();
    }

    @GetMapping("/articles/{article_id}")
    public Result<ArticleVO> getArticle(@PathVariable("article_id") Long articleId) {
        Long currentUserId = UserContext.getCurrentUserId().orElse(null);
        return Result.success(articleService.getVisibleOrMineArticle(articleId, currentUserId));
    }

    @GetMapping("/articles/{article_id}/audit-records")
    public Result<PageVO<AuditRecordVO>> listAuditRecords(
        @PathVariable("article_id") Long articleId,
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        articleService.getMineArticle(articleId);
        return Result.success(articleAuditService.listRecords(pageNo, pageSize, articleId));
    }

}
