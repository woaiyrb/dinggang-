package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IAnnouncementSubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/announcement-submissions")
@RequiredArgsConstructor
public class AdminAnnouncementSubmissionController {
    private final IAnnouncementSubmissionService submissionService;

    @GetMapping
    public Result<PageVO<AnnouncementSubmissionVO>> list(
            @RequestParam(value = "announcement_id", required = false) Long announcementId,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "is_read", required = false) Boolean isRead,
            @RequestParam(value = "page_no", required = false) Integer pageNo,
            @RequestParam(value = "page_size", required = false) Integer pageSize) {
        return Result.success(submissionService.listAdmin(announcementId, keyword, isRead, pageNo, pageSize));
    }

    @GetMapping("/{id}")
    public Result<AnnouncementSubmissionVO> detail(@PathVariable("id") Long id) {
        return Result.success(submissionService.getAdminDetail(id));
    }

    @PatchMapping("/{id}/read")
    public Result<Void> markRead(@PathVariable("id") Long id) {
        submissionService.markRead(id);
        return Result.success();
    }

    @PostMapping("/{id}/read/update")
    public Result<Void> markReadViaPost(@PathVariable("id") Long id) {
        return markRead(id);
    }
}
