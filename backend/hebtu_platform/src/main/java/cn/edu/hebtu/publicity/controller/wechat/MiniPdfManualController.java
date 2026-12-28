package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualCommentVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPdfManualCommentService;
import cn.edu.hebtu.publicity.service.IPdfManualService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mini/pdf-manuals")
@RequiredArgsConstructor
public class MiniPdfManualController {

    private final IPdfManualService pdfManualService;
    private final IPdfManualCommentService pdfManualCommentService;

    @GetMapping
    public Result<PageVO<PdfManualVO>> pageManuals(
        @RequestParam(value = "team_id", required = false) Long teamId,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "sort", required = false) String sort,
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        return Result.success(pdfManualService.pagePublished(teamId, pageNo, pageSize, keyword, sort));
    }

    @GetMapping("/{manual_id}")
    public Result<PdfManualVO> getManual(@PathVariable("manual_id") Long manualId) {
        return Result.success(pdfManualService.getPublishedManual(manualId));
    }

    @PostMapping("/{manual_id}/view")
    public Result<Void> recordView(@PathVariable("manual_id") Long manualId) {
        pdfManualService.recordView(manualId);
        return Result.success();
    }

    @PostMapping("/{manual_id}/like")
    public Result<Void> likeManual(@PathVariable("manual_id") Long manualId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        pdfManualService.likeManual(manualId, userId);
        return Result.success();
    }

    @DeleteMapping("/{manual_id}/like")
    public Result<Void> unlikeManual(@PathVariable("manual_id") Long manualId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        pdfManualService.unlikeManual(manualId, userId);
        return Result.success();
    }

    @PostMapping("/{manual_id}/share")
    public Result<Void> shareManual(@PathVariable("manual_id") Long manualId) {
        pdfManualService.shareManual(manualId);
        return Result.success();
    }

    @GetMapping("/{manual_id}/comments")
    public Result<PageVO<PdfManualCommentVO>> listComments(
        @PathVariable("manual_id") Long manualId,
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize
    ) {
        return Result.success(pdfManualCommentService.listComments(manualId, pageNo, pageSize));
    }

    @PostMapping("/{manual_id}/comments")
    public Result<IdResponseVO> createComment(
        @PathVariable("manual_id") Long manualId,
        @RequestBody CommentCreateRequest request
    ) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        Long commentId = pdfManualCommentService.createComment(manualId, userId, request);
        return Result.success(new IdResponseVO(commentId));
    }
}
