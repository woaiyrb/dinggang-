package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.FeedArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IFeedService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端实习动态接口。
 */
@RestController
@RequestMapping("/user/articles")
@RequiredArgsConstructor
@Validated
public class UserFeedController {

    private final IFeedService feedService;

    /**
     * 查询用户端动态信息流。
     */
    @GetMapping("/feed")
    public Result<PageVO<FeedArticleVO>> listFeed(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "team_id", required = false) Long teamId,
            @RequestParam(name = "author_id", required = false) Long authorId,
            @RequestParam(name = "category_id", required = false) Long categoryId,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "time_range", required = false) String timeRange) {
        Long currentUserId = UserContext.getCurrentUserId().orElse(null);
        return Result.success(feedService.listFeed(pageNo, pageSize, teamId, authorId, categoryId, sort, timeRange, currentUserId));
    }

    @GetMapping("/hot")
    public Result<PageVO<FeedArticleVO>> listHot(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        Long currentUserId = UserContext.getCurrentUserId().orElse(null);
        return Result.success(feedService.listFeed(pageNo, pageSize, null, null, null, "hot", "all", currentUserId));
    }

    @GetMapping("/favorites")
    public Result<PageVO<FeedArticleVO>> listFavorites(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "sort", required = false) String sort) {
        Long currentUserId = UserContext.requireCurrentUser().getUserId();
        return Result.success(feedService.listFavorites(pageNo, pageSize, sort, currentUserId));
    }

    @GetMapping("/likes")
    public Result<PageVO<FeedArticleVO>> listLikes(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        Long currentUserId = UserContext.requireCurrentUser().getUserId();
        return Result.success(feedService.listLikes(pageNo, pageSize, currentUserId));
    }

    @GetMapping("/history")
    public Result<PageVO<FeedArticleVO>> listHistory(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        Long currentUserId = UserContext.requireCurrentUser().getUserId();
        return Result.success(feedService.listHistory(pageNo, pageSize, currentUserId));
    }
}
