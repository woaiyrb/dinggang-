package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.dto.AnnouncementSubmissionRequest;
import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IAnnouncementSubmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Both student clients share exactly the same identity and submission rules. */
@RestController
@RequestMapping({"/user/platform-announcements/{announcement_id}/submissions",
    "/mini/platform-announcements/{announcement_id}/submissions"})
@RequiredArgsConstructor
public class UserAnnouncementSubmissionController {
    private final IAnnouncementSubmissionService submissionService;

    @PostMapping
    public Result<AnnouncementSubmissionVO> submit(@PathVariable("announcement_id") Long announcementId,
            @RequestBody AnnouncementSubmissionRequest request) {
        return Result.success(submissionService.submit(announcementId, request));
    }

    @GetMapping
    public Result<PageVO<AnnouncementSubmissionVO>> listMine(@PathVariable("announcement_id") Long announcementId,
            @RequestParam(value = "page_no", required = false) Integer pageNo,
            @RequestParam(value = "page_size", required = false) Integer pageSize) {
        return Result.success(submissionService.listMine(announcementId, pageNo, pageSize));
    }
}
