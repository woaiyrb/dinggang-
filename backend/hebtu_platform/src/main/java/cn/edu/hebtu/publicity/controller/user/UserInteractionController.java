package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IInteractionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端稿件互动接口。
 */
@RestController
@RequestMapping("/user/articles")
@RequiredArgsConstructor
@Validated
public class UserInteractionController {

    private static final String CLIENT_TYPE = "user";

    private final IInteractionService interactionService;

    /**
     * 点赞稿件。
     */
    @PostMapping("/{article_id}/like")
    public Result<Void> likeArticle(@PathVariable("article_id") Long articleId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        interactionService.likeArticle(articleId, userId);
        return Result.success();
    }

    /**
     * 取消点赞稿件。
     */
    @DeleteMapping("/{article_id}/like")
    public Result<Void> unlikeArticle(@PathVariable("article_id") Long articleId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        interactionService.unlikeArticle(articleId, userId);
        return Result.success();
    }

    @PostMapping("/{article_id}/like/delete")
    public Result<Void> unlikeArticleViaPost(@PathVariable("article_id") Long articleId) {
        return unlikeArticle(articleId);
    }

    /**
     * 收藏稿件。
     */
    @PostMapping("/{article_id}/favorite")
    public Result<Void> favoriteArticle(@PathVariable("article_id") Long articleId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        interactionService.favoriteArticle(articleId, userId);
        return Result.success();
    }

    /**
     * 取消收藏稿件。
     */
    @DeleteMapping("/{article_id}/favorite")
    public Result<Void> unfavoriteArticle(@PathVariable("article_id") Long articleId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        interactionService.unfavoriteArticle(articleId, userId);
        return Result.success();
    }

    @PostMapping("/{article_id}/favorite/delete")
    public Result<Void> unfavoriteArticleViaPost(@PathVariable("article_id") Long articleId) {
        return unfavoriteArticle(articleId);
    }

    /**
     * 记录稿件转发。
     */
    @PostMapping("/{article_id}/share")
    public Result<Void> shareArticle(@PathVariable("article_id") Long articleId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        interactionService.shareArticle(articleId, userId);
        return Result.success();
    }

    /**
     * 记录稿件浏览。
     */
    @PostMapping("/{article_id}/view")
    public Result<Void> recordView(@PathVariable("article_id") Long articleId,
                                   HttpServletRequest request) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        interactionService.recordView(
                articleId,
                userId,
                CLIENT_TYPE,
                request.getRemoteAddr(),
                request.getHeader("User-Agent")
        );
        return Result.success();
    }
}
