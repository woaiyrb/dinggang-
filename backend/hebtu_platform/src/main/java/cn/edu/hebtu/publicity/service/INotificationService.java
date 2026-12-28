package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.NotificationVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

/**
 * 站内通知服务接口。
 */
public interface INotificationService {

    /**
     * 分页查询当前用户通知。
     */
    PageVO<NotificationVO> listNotifications(Long userId,
                                             Integer pageNo,
                                             Integer pageSize,
                                             Boolean unreadOnly,
                                             String bizType,
                                             String category,
                                             String sort,
                                             Boolean excludePlatformAnnouncement);

    /**
     * 标记当前用户通知为已读。
     */
    void markRead(Long userId, Long notificationId);

    /**
     * 删除当前用户通知。
     */
    void delete(Long userId, Long notificationId);

    /**
     * 查询当前用户未读通知数。
     */
    Long countUnread(Long userId);

    /**
     * 创建站内通知并尝试推送到微信。
     */
    void createNotification(Long userId, String title, String content, String bizType, Long bizId);
}
