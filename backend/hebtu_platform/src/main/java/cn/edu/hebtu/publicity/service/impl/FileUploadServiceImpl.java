package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.mapper.AttachmentMapper;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.service.IFileUploadService;
import cn.edu.hebtu.publicity.utils.UploadFileValidator;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileUploadServiceImpl implements IFileUploadService {
   private final FileStorageService fileStorageService;
   private final AttachmentMapper attachmentMapper;

   public FileUploadResponseVO upload(MultipartFile file, String bizType) {
      String safeBizType = StringUtils.hasText(bizType) ? bizType.trim() : "attachment";
      FileStorageService.UploadResult result = this.fileStorageService.upload(file, safeBizType);
      String fileType = UploadFileValidator.storedMimeType(result.fileName());
      this.attachmentMapper.insert(result.fileName(), result.originalName(), fileType, result.fileUrl(), result.fileSize(), result.storageKey(), safeBizType, (Long)null, (Long)UserContext.getCurrentUserId().orElse(null));
      return new FileUploadResponseVO(result.fileUrl(), result.fileName(), fileType, result.fileSize());
   }

   @Generated
   public FileUploadServiceImpl(final FileStorageService fileStorageService, final AttachmentMapper attachmentMapper) {
      this.fileStorageService = fileStorageService;
      this.attachmentMapper = attachmentMapper;
   }
}
