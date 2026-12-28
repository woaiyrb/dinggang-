package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 通用附件上传服务。
 */
public interface IFileUploadService {

    FileUploadResponseVO upload(MultipartFile file, String bizType);
}
