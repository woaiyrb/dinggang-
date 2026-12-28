package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.CommentAuditRequest;
import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.CommentVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ICommentAuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台评论审核接口。
 */
@RestController
@RequestMapping("/admin/comments")
@RequiredArgsConstructor
@Validated
public class AdminCommentController {

    private final ICommentAuditService commentAuditService;

    /**
     * 查询后台评论审核列表。
     */
    @GetMapping
    public Result<PageVO<CommentVO>> listComments(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "status", required = false) Integer status,
            @RequestParam(name = "article_id", required = false) Long articleId,
            @RequestParam(name = "user_id", required = false) Long userId,
            @RequestParam(name = "keyword", required = false) String keyword) {
        return Result.success(commentAuditService.listComments(
                pageNo,
                pageSize,
                status,
                articleId,
                userId,
                keyword
        ));
    }

    /**
     * 审核评论。
     */
    @PatchMapping("/{comment_id}/audit")
    public Result<Void> auditComment(@PathVariable("comment_id") Long commentId,
                                     @RequestBody CommentAuditRequest request) {
        Long auditorId = UserContext.requireCurrentUser().getUserId();
        commentAuditService.auditComment(commentId, auditorId, request);
        return Result.success();
    }

    @PostMapping("/{comment_id}/audit/update")
    public Result<Void> auditCommentViaPost(@PathVariable("comment_id") Long commentId,
                                     @RequestBody CommentAuditRequest request) {
        return auditComment(commentId, request);
    }

    /**
     * 删除评论。
     */
    @org.springframework.web.bind.annotation.DeleteMapping("/{comment_id}")
    public Result<Void> deleteComment(@PathVariable("comment_id") Long commentId) {
        commentAuditService.deleteComment(commentId);
        return Result.success();
    }

    @PostMapping("/{comment_id}/delete")
    public Result<Void> deleteCommentViaPost(@PathVariable("comment_id") Long commentId) {
        return deleteComment(commentId);
    }

    /**
     * 修改评论。
     */
    @org.springframework.web.bind.annotation.PutMapping("/{comment_id}")
    public Result<Void> updateComment(@PathVariable("comment_id") Long commentId,
                                      @RequestBody CommentCreateRequest request) {
        commentAuditService.updateComment(commentId, request.getContent());
        return Result.success();
    }

    @PostMapping("/{comment_id}/update")
    public Result<Void> updateCommentViaPost(@PathVariable("comment_id") Long commentId,
                                      @RequestBody CommentCreateRequest request) {
        return updateComment(commentId, request);
    }
}
