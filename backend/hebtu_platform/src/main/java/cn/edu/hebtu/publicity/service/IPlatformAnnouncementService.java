package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.PlatformAnnouncementRequest;
import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementReadStatVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementVO;
import java.util.List;

/**
 * 平台公告服务。
 */
public interface IPlatformAnnouncementService {

    PageVO<PlatformAnnouncementVO> pageAdminAnnouncements(Integer pageNo, Integer pageSize, String keyword);

    PageVO<PlatformAnnouncementVO> listPublishedAnnouncements(
        Integer pageNo,
        Integer pageSize,
        String keyword,
        Boolean unreadOnly,
        Long userId
    );

    Long createAnnouncement(PlatformAnnouncementRequest request);

    PlatformAnnouncementVO getPublishedAnnouncement(Long announcementId);

    void updateAnnouncement(Long announcementId, PlatformAnnouncementRequest request);

    void markAnnouncementRead(Long announcementId, Long userId);

    List<PlatformAnnouncementReadStatVO> listReadStats(Long announcementId);

    int remindUnreadUsers(Long announcementId);

    void deleteAnnouncement(Long announcementId);

    void sortAnnouncements(SortRequest request);
}
