package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleCommentVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IArticleCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序稿件评论接口。
 */
@RestController
@RequestMapping("/mini/articles")
@RequiredArgsConstructor
@Validated
public class MiniCommentController {

    private final IArticleCommentService articleCommentService;

    /**
     * 查询稿件评论列表。
     */
    @GetMapping("/{article_id}/comments")
    public Result<PageVO<ArticleCommentVO>> listComments(
            @PathVariable("article_id") Long articleId,
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        return Result.success(articleCommentService.listComments(articleId, pageNo, pageSize));
    }

    /**
     * 发表评论。
     */
    @PostMapping("/{article_id}/comments")
    public Result<IdResponseVO> createComment(@PathVariable("article_id") Long articleId,
                                              @RequestBody CommentCreateRequest request) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        Long commentId = articleCommentService.createComment(articleId, userId, request);
        return Result.success(new IdResponseVO(commentId));
    }
}
