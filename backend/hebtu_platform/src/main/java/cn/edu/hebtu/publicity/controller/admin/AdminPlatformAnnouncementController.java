package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.PlatformAnnouncementRequest;
import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementReadStatVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPlatformAnnouncementService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端平台公告接口。
 */
@RestController
@RequestMapping("/admin/platform-announcements")
@RequiredArgsConstructor
@Validated
public class AdminPlatformAnnouncementController {

    private final IPlatformAnnouncementService platformAnnouncementService;

    @GetMapping
    public Result<PageVO<PlatformAnnouncementVO>> listAnnouncements(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "keyword", required = false) String keyword) {
        return Result.success(platformAnnouncementService.pageAdminAnnouncements(pageNo, pageSize, keyword));
    }

    @PostMapping
    public Result<IdResponseVO> createAnnouncement(@RequestBody PlatformAnnouncementRequest request) {
        return Result.success(new IdResponseVO(platformAnnouncementService.createAnnouncement(request)));
    }

    @PatchMapping("/{announcement_id}")
    public Result<Void> updateAnnouncement(@PathVariable("announcement_id") Long announcementId,
                                           @RequestBody PlatformAnnouncementRequest request) {
        platformAnnouncementService.updateAnnouncement(announcementId, request);
        return Result.success();
    }

    @PostMapping("/{announcement_id}/update")
    public Result<Void> updateAnnouncementViaPost(@PathVariable("announcement_id") Long announcementId,
                                                  @RequestBody PlatformAnnouncementRequest request) {
        return updateAnnouncement(announcementId, request);
    }

    @GetMapping("/{announcement_id}/read-stats")
    public Result<List<PlatformAnnouncementReadStatVO>> listReadStats(
            @PathVariable("announcement_id") Long announcementId) {
        return Result.success(platformAnnouncementService.listReadStats(announcementId));
    }

    @PostMapping("/{announcement_id}/remind-unread")
    public Result<Integer> remindUnreadUsers(@PathVariable("announcement_id") Long announcementId) {
        return Result.success(platformAnnouncementService.remindUnreadUsers(announcementId));
    }

    @DeleteMapping("/{announcement_id}")
    public Result<Void> deleteAnnouncement(@PathVariable("announcement_id") Long announcementId) {
        platformAnnouncementService.deleteAnnouncement(announcementId);
        return Result.success();
    }

    @PostMapping("/{announcement_id}/delete")
    public Result<Void> deleteAnnouncementViaPost(@PathVariable("announcement_id") Long announcementId) {
        return deleteAnnouncement(announcementId);
    }

    @PutMapping("/sort")
    public Result<Void> sortAnnouncements(@RequestBody SortRequest request) {
        platformAnnouncementService.sortAnnouncements(request);
        return Result.success();
    }

    @PostMapping("/sort/update")
    public Result<Void> sortAnnouncementsViaPost(@RequestBody SortRequest request) {
        return sortAnnouncements(request);
    }
}
