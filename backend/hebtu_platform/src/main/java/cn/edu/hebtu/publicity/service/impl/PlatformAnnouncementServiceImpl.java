package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.PlatformAnnouncementRequest;
import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.pojo.PlatformAnnouncement;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementReadStatVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.PlatformAnnouncementMapper;
import cn.edu.hebtu.publicity.mapper.AnnouncementSubmissionMapper;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IPlatformAnnouncementService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 平台公告服务实现。
 */
@Service
@RequiredArgsConstructor
public class PlatformAnnouncementServiceImpl implements IPlatformAnnouncementService {

    private static final int DEFAULT_STATUS = 1;
    private static final int DEFAULT_SORT_NO = 0;
    private static final int MAX_PAGE_SIZE = 100;
    private static final String ANNOUNCEMENT_BIZ_TYPE = "PLATFORM_ANNOUNCEMENT";
    private static final String ANNOUNCEMENT_REMIND_BIZ_TYPE = "PLATFORM_ANNOUNCEMENT_REMIND";

    private final PlatformAnnouncementMapper platformAnnouncementMapper;

    private final NotificationMapper notificationMapper;

    private final PermissionService permissionService;

    private final ApplicationEventPublisher applicationEventPublisher;

    private final AnnouncementSubmissionMapper announcementSubmissionMapper;

    @Override
    public PageVO<PlatformAnnouncementVO> pageAdminAnnouncements(Integer pageNo, Integer pageSize, String keyword) {
        permissionService.requireAdmin();
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanKeyword = normalizeText(keyword);
        List<PlatformAnnouncementVO> items = platformAnnouncementMapper.selectAdminPage(
            cleanKeyword,
            offset,
            safePageSize
        );
        Long total = platformAnnouncementMapper.countAdminPage(cleanKeyword);
        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<PlatformAnnouncementVO> listPublishedAnnouncements(
            Integer pageNo,
            Integer pageSize,
            String keyword,
            Boolean unreadOnly,
            Long userId) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanKeyword = normalizeText(keyword);
        boolean safeUnreadOnly = Boolean.TRUE.equals(unreadOnly);
        Long filterUserId = userId;
        List<PlatformAnnouncementVO> items = platformAnnouncementMapper.selectPublishedPage(
            cleanKeyword,
            filterUserId,
            safeUnreadOnly,
            offset,
            safePageSize
        );
        Long total = platformAnnouncementMapper.countPublished(cleanKeyword, filterUserId, safeUnreadOnly);
        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public PlatformAnnouncementVO getPublishedAnnouncement(Long announcementId) {
        requireId(announcementId);
        PlatformAnnouncementVO announcement = platformAnnouncementMapper.selectPublishedById(announcementId);
        if (announcement == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在或已下线");
        }
        return announcement;
    }

    @Override
    @Transactional
    public Long createAnnouncement(PlatformAnnouncementRequest request) {
        permissionService.requireAdmin();
        validateRequest(request);
        PlatformAnnouncement announcement = buildAnnouncement(null, request);
        announcement.setPublisherId(UserContext.getCurrentUserId().orElse(null));
        announcement.setPublishTime(LocalDateTime.now());
        platformAnnouncementMapper.insert(announcement);
        if (announcement.getStatus() != null && announcement.getStatus() == DEFAULT_STATUS) {
            publishAnnouncementNotifications(announcement.getId(), announcement.getTitle(), announcement.getContent());
        }
        return announcement.getId();
    }

    @Override
    @Transactional
    public void updateAnnouncement(Long announcementId, PlatformAnnouncementRequest request) {
        permissionService.requireAdmin();
        requireId(announcementId);
        PlatformAnnouncement existing = platformAnnouncementMapper.selectByIdForUpdate(announcementId);
        if (existing == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在");
        }
        validateRequest(request);
        PlatformAnnouncement announcement = buildAnnouncement(announcementId, request);
        if (request.getSubmissionEnabled() == null) {
            announcement.setSubmissionEnabled(Boolean.TRUE.equals(existing.getSubmissionEnabled()));
        }
        if (request.getSubmissionRequirements() == null) {
            announcement.setSubmissionRequirements(existing.getSubmissionRequirements());
        }
        platformAnnouncementMapper.update(announcement);
        if (!Integer.valueOf(DEFAULT_STATUS).equals(existing.getStatus())
            && Integer.valueOf(DEFAULT_STATUS).equals(announcement.getStatus())) {
            publishAnnouncementNotifications(announcementId, announcement.getTitle(), announcement.getContent());
        }
    }

    @Override
    @Transactional
    public void markAnnouncementRead(Long announcementId, Long userId) {
        requireId(announcementId);
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不能为空");
        }
        PlatformAnnouncement announcement = platformAnnouncementMapper.selectByIdForUpdate(announcementId);
        if (announcement == null || !Integer.valueOf(1).equals(announcement.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在或未发布");
        }
        notificationMapper.insertMissingAnnouncementRead(userId, announcementId);
        notificationMapper.markReadByBiz(userId, ANNOUNCEMENT_BIZ_TYPE, announcementId);
        notificationMapper.markReadByBiz(userId, ANNOUNCEMENT_REMIND_BIZ_TYPE, announcementId);
    }

    @Override
    public List<PlatformAnnouncementReadStatVO> listReadStats(Long announcementId) {
        permissionService.requireAdmin();
        requireId(announcementId);
        if (platformAnnouncementMapper.selectById(announcementId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在");
        }
        return platformAnnouncementMapper.selectReadStats(announcementId);
    }

    @Override
    @Transactional
    public int remindUnreadUsers(Long announcementId) {
        permissionService.requireAdmin();
        requireId(announcementId);
        PlatformAnnouncement announcement = platformAnnouncementMapper.selectById(announcementId);
        if (announcement == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在");
        }
        String title = "平台公告阅读提醒：" + announcement.getTitle();
        String content = "请及时查看并确认平台公告《" + announcement.getTitle() + "》。";
        notificationMapper.deleteUnreadByBiz(ANNOUNCEMENT_REMIND_BIZ_TYPE, announcementId);
        return notificationMapper.insertReminderForUnreadAnnouncement(
            title,
            content,
            ANNOUNCEMENT_BIZ_TYPE,
            ANNOUNCEMENT_REMIND_BIZ_TYPE,
            announcementId
        );
    }

    @Override
    @Transactional
    public void deleteAnnouncement(Long announcementId) {
        permissionService.requireAdmin();
        requireId(announcementId);
        if (platformAnnouncementMapper.selectByIdForUpdate(announcementId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在");
        }
        if (announcementSubmissionMapper.countByAnnouncementId(announcementId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该公告已有投稿，不能删除，请关闭收稿或将公告下线");
        }
        if (platformAnnouncementMapper.deleteById(announcementId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "平台公告不存在");
        }
    }

    @Override
    public void sortAnnouncements(SortRequest request) {
        permissionService.requireAdmin();
        if (request == null || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "排序项不能为空");
        }
        for (SortRequest.Item item : request.getItems()) {
            if (item == null || item.getId() == null || item.getSortNo() == null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "排序项参数不完整");
            }
        }
        platformAnnouncementMapper.batchUpdateSort(request.getItems());
    }

    private PlatformAnnouncement buildAnnouncement(Long announcementId, PlatformAnnouncementRequest request) {
        PlatformAnnouncement announcement = new PlatformAnnouncement();
        announcement.setId(announcementId);
        announcement.setTitle(request.getTitle().trim());
        announcement.setContent(request.getContent().trim());
        announcement.setSubmissionEnabled(Boolean.TRUE.equals(request.getSubmissionEnabled()));
        announcement.setSubmissionRequirements(normalizeText(request.getSubmissionRequirements()));
        announcement.setStatus(request.getStatus() == null ? DEFAULT_STATUS : request.getStatus());
        announcement.setSortNo(request.getSortNo() == null ? DEFAULT_SORT_NO : request.getSortNo());
        return announcement;
    }

    private void validateRequest(PlatformAnnouncementRequest request) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "平台公告参数不能为空");
        }
        if (!StringUtils.hasText(request.getTitle())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "公告标题不能为空");
        }
        if (!StringUtils.hasText(request.getContent())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "公告内容不能为空");
        }
        if (request.getSubmissionRequirements() != null && request.getSubmissionRequirements().length() > 2000) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "投稿要求不能超过 2000 字符");
        }
        Integer status = request.getStatus() == null ? DEFAULT_STATUS : request.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
    }

    private String normalizeText(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void requireId(Long announcementId) {
        if (announcementId == null || announcementId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "平台公告 ID 不能为空");
        }
    }

    private void publishAnnouncementNotifications(Long announcementId, String title, String content) {
        notificationMapper.insertNotificationForActiveUsers(
            "平台公告：" + title,
            content,
            ANNOUNCEMENT_BIZ_TYPE,
            announcementId
        );

        // 发送全员微信模板消息
        java.util.Map<String, String> wechatParams = new java.util.HashMap<>();
        wechatParams.put("thing1", title.length() > 20 ? title.substring(0, 17) + "..." : title);
        wechatParams.put("phrase2", content.length() > 20 ? content.substring(0, 17) + "..." : content);
        wechatParams.put("thing3", "请登录查看详情");
        wechatParams.put("time3", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        applicationEventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatNotifyEvent(
                this,
                cn.edu.hebtu.publicity.entity.enums.WechatNotifyType.PLATFORM_ANNOUNCEMENT,
                null, // null 代表全员发送
                wechatParams,
                "/pages/announcement/detail?id=" + announcementId
        ));
    }
}
