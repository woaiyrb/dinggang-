package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.AnnouncementSubmissionRequest;
import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

public interface IAnnouncementSubmissionService {
    AnnouncementSubmissionVO submit(Long announcementId, AnnouncementSubmissionRequest request);
    PageVO<AnnouncementSubmissionVO> listMine(Long announcementId, Integer pageNo, Integer pageSize);
    PageVO<AnnouncementSubmissionVO> listAdmin(Long announcementId, String keyword, Boolean isRead,
        Integer pageNo, Integer pageSize);
    AnnouncementSubmissionVO getAdminDetail(Long id);
    void markRead(Long id);
}
