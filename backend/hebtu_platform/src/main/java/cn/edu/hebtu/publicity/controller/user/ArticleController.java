package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ArticleSaveRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetUploadVO;
import cn.edu.hebtu.publicity.entity.vo.ArticleVO;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ArticleService;
import cn.edu.hebtu.publicity.service.IArticleAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户端投稿接口。
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
@Validated
public class ArticleController {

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

    @PostMapping("/articles/{article_id}/update")
    public Result<Void> updateArticleViaPost(
        @PathVariable("article_id") Long articleId,
        @RequestBody ArticleSaveRequest request
    ) {
        return updateArticle(articleId, request);
    }

    @PostMapping("/articles/{article_id}/submit")
    public Result<Void> submitArticle(@PathVariable("article_id") Long articleId) {
        articleService.submitArticle(articleId);
        return Result.success();
    }

    @PostMapping("/articles/{article_id}/withdraw")
    public Result<Void> withdrawArticle(@PathVariable("article_id") Long articleId) {
        articleService.withdrawArticle(articleId);
        return Result.success();
    }

    @GetMapping("/articles/{article_id}")
    public Result<ArticleVO> getArticle(@PathVariable("article_id") Long articleId) {
        Long currentUserId = UserContext.getCurrentUserId().orElse(null);
        return Result.success(articleService.getVisibleOrMineArticle(articleId, currentUserId));
    }

    @GetMapping("/articles/{article_id}/audit-records")
    public Result<PageVO<AuditRecordVO>> listMineAuditRecords(
        @PathVariable("article_id") Long articleId,
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        articleService.getMineArticle(articleId);
        return Result.success(articleAuditService.listRecords(pageNo, pageSize, articleId));
    }

    @GetMapping("/articles/mine")
    public Result<PageVO<ArticleVO>> listMineArticles(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "status", required = false) Integer status,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "category_id", required = false) Long categoryId,
        @RequestParam(value = "start_date", required = false) String startDate,
        @RequestParam(value = "end_date", required = false) String endDate
    ) {
        return Result.success(articleService.listMineArticles(pageNo, pageSize, status, keyword, categoryId, startDate, endDate));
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

    @PostMapping("/drafts/{article_id}/delete")
    public Result<Void> deleteDraftViaPost(@PathVariable("article_id") Long articleId) {
        return deleteDraft(articleId);
    }

    @DeleteMapping("/articles/{article_id}")
    public Result<Void> deleteMineArticle(@PathVariable("article_id") Long articleId) {
        articleService.deleteMineArticle(articleId);
        return Result.success();
    }

    @PostMapping("/articles/{article_id}/delete")
    public Result<Void> deleteMineArticleViaPost(@PathVariable("article_id") Long articleId) {
        return deleteMineArticle(articleId);
    }

    @PatchMapping("/articles/{article_id}/pin")
    public Result<Void> pinMineArticle(
        @PathVariable("article_id") Long articleId,
        @RequestBody java.util.Map<String, Boolean> request
    ) {
        articleService.pinMineArticle(articleId, request != null && Boolean.TRUE.equals(request.get("is_pinned")));
        return Result.success();
    }

    @PostMapping("/articles/{article_id}/pin/update")
    public Result<Void> pinMineArticleViaPost(
        @PathVariable("article_id") Long articleId,
        @RequestBody java.util.Map<String, Boolean> request
    ) {
        return pinMineArticle(articleId, request);
    }

    @PostMapping(value = "/articles/assets/images", consumes = "multipart/form-data")
    public Result<ArticleAssetUploadVO> uploadImage(@RequestParam("file") MultipartFile file) {
        return Result.success(articleService.uploadImage(file));
    }

    @PostMapping(value = "/articles/cover", consumes = "multipart/form-data")
    public Result<ArticleAssetUploadVO> uploadCover(@RequestParam("file") MultipartFile file) {
        return Result.success(articleService.uploadCover(file));
    }
}
