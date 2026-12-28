package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPlatformAnnouncementService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端平台公告接口。
 */
@RestController
@RequestMapping("/user/platform-announcements")
@RequiredArgsConstructor
public class UserPlatformAnnouncementController {

    private final IPlatformAnnouncementService platformAnnouncementService;

    @GetMapping
    public Result<PageVO<PlatformAnnouncementVO>> listPublishedAnnouncements(
            @RequestParam(value = "page_no", defaultValue = "1") Integer pageNo,
            @RequestParam(value = "page_size", defaultValue = "10") Integer pageSize,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "unread_only", required = false) Boolean unreadOnly) {
        Long userId = UserContext.getCurrentUserId().orElse(null);
        return Result.success(platformAnnouncementService.listPublishedAnnouncements(pageNo, pageSize, keyword, unreadOnly, userId));
    }

    @PatchMapping("/{announcement_id}/read")
    public Result<Void> markRead(@PathVariable("announcement_id") Long announcementId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        platformAnnouncementService.markAnnouncementRead(announcementId, userId);
        return Result.success();
    }

    @PostMapping("/{announcement_id}/read")
    public Result<Void> markReadViaPost(@PathVariable("announcement_id") Long announcementId) {
        return markRead(announcementId);
    }

    @GetMapping("/{announcement_id}")
    public Result<PlatformAnnouncementVO> detail(@PathVariable("announcement_id") Long announcementId) {
        return Result.success(platformAnnouncementService.getPublishedAnnouncement(announcementId));
    }
}
