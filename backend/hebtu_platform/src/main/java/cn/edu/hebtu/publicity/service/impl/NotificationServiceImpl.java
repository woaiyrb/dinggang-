package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.NotificationVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.INotificationService;
import cn.edu.hebtu.publicity.utils.WechatMpUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 站内通知服务实现。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationServiceImpl implements INotificationService {

    private static final String CHANNEL_OA = "oa";
    private static final String CHANNEL_KEY = "notification.channel";

    private final NotificationMapper notificationMapper;
    private final UserMapper userMapper;
    private final WechatMpUtils wechatMpUtils;
    private final SystemSettingMapper systemSettingMapper;

    @Value("${app.wechat.official.test-account:false}")
    private boolean isTestAccount;

    @Value("${app.wechat.official.public-base-url:}")
    private String platformWebUrl;

    @Value("${app.wechat.official.template-id:}")
    private String defaultTemplateId;

    @Override
    public PageVO<NotificationVO> listNotifications(Long userId,
                                                    Integer pageNo,
                                                    Integer pageSize,
                                                    Boolean unreadOnly,
                                                    String bizType,
                                                    String category,
                                                    String sort,
                                                    Boolean excludePlatformAnnouncement) {
        requireUserId(userId);

        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 50);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanBizType = normalizeBizType(bizType);
        String cleanCategory = normalizeCategory(category);
        String cleanSort = normalizeSort(sort);
        boolean filterUnreadOnly = Boolean.TRUE.equals(unreadOnly);
        boolean filterPlatformAnnouncement = Boolean.TRUE.equals(excludePlatformAnnouncement);

        List<NotificationVO> items = notificationMapper.selectPageByUserId(
                userId,
                filterUnreadOnly,
                cleanBizType,
                cleanCategory,
                cleanSort,
                filterPlatformAnnouncement,
                offset,
                safePageSize
        );
        Long total = notificationMapper.selectCountByUserId(
                userId,
                filterUnreadOnly,
                cleanBizType,
                cleanCategory,
                filterPlatformAnnouncement
        );

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        requireUserId(userId);
        if (notificationId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "通知ID不能为空");
        }

        NotificationVO notification = notificationMapper.selectByIdAndUserId(notificationId, userId);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }

        notificationMapper.markRead(notificationId, userId);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long notificationId) {
        requireUserId(userId);
        if (notificationId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "通知ID不能为空");
        }

        NotificationVO notification = notificationMapper.selectByIdAndUserId(notificationId, userId);
        if (notification == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }

        notificationMapper.deleteByIdAndUserId(notificationId, userId);
    }

    @Override
    public Long countUnread(Long userId) {
        requireUserId(userId);
        return notificationMapper.selectUnreadCount(userId);
    }

    @Override
    @Transactional
    public void createNotification(Long userId, String title, String content, String bizType, Long bizId) {
        requireUserId(userId);
        notificationMapper.insertNotification(userId, title, content, bizType, bizId);

        String channel = systemSettingMapper.selectValueByKey(CHANNEL_KEY);
        if (!CHANNEL_OA.equals(channel)) {
            return;
        }

        try {
            SysUser user = userMapper.selectById(userId);
            if (user != null && StringUtils.hasText(user.getOpenid()) && StringUtils.hasText(defaultTemplateId)) {
                Map<String, String> params = new HashMap<>();
                params.put("first", title);
                params.put("keyword1", bizType);
                params.put("keyword2", "系统通知");
                params.put("remark", content);

                String jumpUrl = isTestAccount ? platformWebUrl : "";
                wechatMpUtils.sendTemplateMsg(user.getOpenid(), defaultTemplateId, jumpUrl, params);
            }
        } catch (Exception e) {
            log.error("Failed to push WeChat template message for notification. User: {}", userId, e);
        }
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不能为空");
        }
    }

    private String normalizeBizType(String bizType) {
        if (!StringUtils.hasText(bizType)) {
            return null;
        }
        return bizType.trim();
    }

    private String normalizeCategory(String category) {
        if (!StringUtils.hasText(category)) {
            return null;
        }
        String normalized = category.trim().toLowerCase();
        return switch (normalized) {
            case "system", "reply", "mention", "like" -> normalized;
            default -> null;
        };
    }

    private String normalizeSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return null;
        }
        String normalized = sort.trim().toLowerCase();
        return switch (normalized) {
            case "new", "latest" -> "new";
            case "old", "unread", "read" -> normalized;
            default -> null;
        };
    }
}
