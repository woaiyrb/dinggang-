package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IFileUploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户端附件上传接口。
 */
@RestController
@RequiredArgsConstructor
public class UserAttachmentController {

    private final IFileUploadService fileUploadService;

    @PostMapping(value = "/user/attachments/upload", consumes = "multipart/form-data")
    public Result<FileUploadResponseVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.success(fileUploadService.upload(file, "user-attachment"));
    }
}
