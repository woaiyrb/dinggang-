package cn.edu.hebtu.publicity.controller.user;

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
 * 用户端最新评论聚合接口。
 */
@RestController
@RequestMapping("/user/comments")
@RequiredArgsConstructor
@Validated
public class UserLatestCommentController {

    private final IArticleCommentService articleCommentService;

    /**
     * 查询全站最新评论。
     */
    @GetMapping("/latest")
    public Result<PageVO<LatestCommentVO>> listLatestComments(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "sort", required = false) String sort) {
        return Result.success(articleCommentService.listLatestComments(pageNo, pageSize, keyword, sort));
    }
}
