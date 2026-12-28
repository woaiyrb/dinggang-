package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.entity.vo.TeamImageVO;
import cn.edu.hebtu.publicity.mapper.AttachmentMapper;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IFileUploadService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 管理端附件上传接口。
 */
@RestController
@RequestMapping("/admin/attachments")
@RequiredArgsConstructor
public class AttachmentController {

    private final IFileUploadService fileUploadService;
    private final AttachmentMapper attachmentMapper;

    @GetMapping
    public Result<List<TeamImageVO>> list(
        @RequestParam(value = "biz_type", required = false) String bizType
    ) {
        String cleanBizType = StringUtils.hasText(bizType) ? bizType.trim() : "admin";
        return Result.success(attachmentMapper.selectRecentByBizType(cleanBizType, 200));
    }

    @PostMapping(value = "/upload", consumes = "multipart/form-data")
    public Result<FileUploadResponseVO> upload(
        @RequestParam("file") MultipartFile file,
        @RequestParam(value = "biz_type", required = false) String bizType
    ) {
        String cleanBizType = StringUtils.hasText(bizType) ? bizType.trim() : "admin";
        return Result.success(fileUploadService.upload(file, cleanBizType));
    }
}
