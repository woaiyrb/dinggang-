package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.entity.vo.LatestCommentVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IArticleCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Mini program latest comments.
 */
@RestController
@RequestMapping("/mini/comments")
@RequiredArgsConstructor
@Validated
public class MiniLatestCommentController {

    private final IArticleCommentService articleCommentService;

    @GetMapping("/latest")
    public Result<PageVO<LatestCommentVO>> listLatestComments(
        @RequestParam(name = "page_no", required = false) Integer pageNo,
        @RequestParam(name = "page_size", required = false) Integer pageSize
    ) {
        return Result.success(articleCommentService.listLatestComments(pageNo, pageSize, null, null));
    }
}
