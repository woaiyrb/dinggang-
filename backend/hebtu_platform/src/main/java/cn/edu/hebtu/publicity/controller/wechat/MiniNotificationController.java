package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.NotificationVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.INotificationService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序站内通知接口。
 */
@RestController
@RequestMapping("/mini/notifications")
@RequiredArgsConstructor
@Validated
public class MiniNotificationController {

    private final INotificationService notificationService;

    /**
     * 查询当前用户通知列表。
     */
    @GetMapping
    public Result<PageVO<NotificationVO>> listNotifications(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "unread_only", required = false) Boolean unreadOnly,
            @RequestParam(name = "biz_type", required = false) String bizType,
            @RequestParam(name = "category", required = false) String category,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "exclude_platform_announcement", required = false) Boolean excludePlatformAnnouncement) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        return Result.success(notificationService.listNotifications(
                userId,
                pageNo,
                pageSize,
                unreadOnly,
                bizType,
                category,
                sort,
                excludePlatformAnnouncement
        ));
    }

    /**
     * 标记当前用户通知为已读。
     */
    @PatchMapping("/{notification_id}/read")
    public Result<Void> markRead(@PathVariable("notification_id") Long notificationId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        notificationService.markRead(userId, notificationId);
        return Result.success();
    }

    /**
     * 查询当前用户未读通知数。
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        Long userId = UserContext.requireCurrentUser().getUserId();
        return Result.success(Map.of("count", notificationService.countUnread(userId)));
    }
}
