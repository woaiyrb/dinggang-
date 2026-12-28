package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.UserNotificationPreferenceRequest;
import cn.edu.hebtu.publicity.entity.vo.NotificationVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserNotificationPreferenceVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.INotificationService;
import cn.edu.hebtu.publicity.service.IUserNotificationPreferenceService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端站内通知接口。
 */
@RestController
@RequestMapping("/user/notifications")
@RequiredArgsConstructor
@Validated
public class UserNotificationController {

    private final INotificationService notificationService;
    private final IUserNotificationPreferenceService notificationPreferenceService;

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

    @PostMapping("/{notification_id}/read/update")
    public Result<Void> markReadViaPost(@PathVariable("notification_id") Long notificationId) {
        return markRead(notificationId);
    }

    /**
     * 删除当前用户通知。
     */
    @DeleteMapping("/{notification_id}")
    public Result<Void> delete(@PathVariable("notification_id") Long notificationId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        notificationService.delete(userId, notificationId);
        return Result.success();
    }

    @PostMapping("/{notification_id}/delete")
    public Result<Void> deleteViaPost(@PathVariable("notification_id") Long notificationId) {
        return delete(notificationId);
    }

    /**
     * 查询当前用户未读通知数。
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> unreadCount() {
        Long userId = UserContext.requireCurrentUser().getUserId();
        return Result.success(Map.of("count", notificationService.countUnread(userId)));
    }

    @GetMapping("/preferences")
    public Result<UserNotificationPreferenceVO> getPreferences() {
        Long userId = UserContext.requireCurrentUser().getUserId();
        return Result.success(notificationPreferenceService.getPreferences(userId));
    }

    @PatchMapping("/preferences")
    public Result<UserNotificationPreferenceVO> updatePreferences(
            @RequestBody(required = false) UserNotificationPreferenceRequest request) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        return Result.success(notificationPreferenceService.updatePreferences(userId, request));
    }

    @PostMapping("/preferences/update")
    public Result<UserNotificationPreferenceVO> updatePreferencesViaPost(
            @RequestBody(required = false) UserNotificationPreferenceRequest request) {
        return updatePreferences(request);
    }
}
