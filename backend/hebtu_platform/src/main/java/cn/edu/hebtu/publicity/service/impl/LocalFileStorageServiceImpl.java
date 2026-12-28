package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.utils.UploadFileValidator;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalFileStorageServiceImpl implements FileStorageService {
   private static final Set<String> IMAGE_BUSINESSES = Set.of("article-image", "article-cover", "xiumi-image", "pdf_manual_cover", "team_image", "team_avatar", "avatar", "team-featured", "home-carousel");
   private final Path uploadRoot;

   public LocalFileStorageServiceImpl(@Value("${app.upload.dir:${user.dir}/uploads}") String uploadDir) {
      this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
   }

   public FileStorageService.UploadResult upload(MultipartFile file, String bizType) {
      String safeBizType = StringUtils.hasText(bizType) ? bizType.trim().toLowerCase(Locale.ROOT) : "other";
      if (!safeBizType.matches("[a-z0-9][a-z0-9_-]{0,63}")) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Invalid upload business type");
      } else if ("pdf".equals(safeBizType)) {
         return this.uploadPdf(file);
      } else {
         UploadFileValidator.Format format = UploadFileValidator.validate(file);
         if (IMAGE_BUSINESSES.contains(safeBizType) && format == UploadFileValidator.Format.PDF) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "Only image files are supported");
         } else {
            String originalName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "upload.bin";
            String var10000 = String.valueOf(UUID.randomUUID());
            String fileName = var10000 + format.extension();
            String storageKey = safeBizType + "/" + String.valueOf(LocalDate.now()) + "/" + fileName;
            return this.save(file, fileName, originalName, storageKey);
         }
      }
   }

   public FileStorageService.UploadResult uploadPdf(MultipartFile file) {
      if (UploadFileValidator.validate(file) != UploadFileValidator.Format.PDF) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Only PDF files are supported");
      } else {
         String originalName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "manual.pdf";
         String fileName = String.valueOf(UUID.randomUUID()) + ".pdf";
         String var10000 = String.valueOf(LocalDate.now());
         String storageKey = "pdf/" + var10000 + "/" + fileName;
         return this.save(file, fileName, originalName, storageKey);
      }
   }

   private FileStorageService.UploadResult save(MultipartFile file, String fileName, String originalName, String storageKey) {
      Path target = this.uploadRoot.resolve(storageKey).normalize();
      if (!target.startsWith(this.uploadRoot)) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Invalid upload path");
      } else {
         try {
            Files.createDirectories(target.getParent());
            InputStream inputStream = file.getInputStream();

            try {
               Files.copy(inputStream, target, new CopyOption[]{StandardCopyOption.REPLACE_EXISTING});
            } catch (Throwable var10) {
               if (inputStream != null) {
                  try {
                     inputStream.close();
                  } catch (Throwable var9) {
                     var10.addSuppressed(var9);
                  }
               }

               throw var10;
            }

            if (inputStream != null) {
               inputStream.close();
            }

            return new FileStorageService.UploadResult(fileName, originalName, this.buildLocalFileUrl(storageKey), file.getSize(), storageKey);
         } catch (IOException var11) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "File upload failed");
         }
      }
   }

   private String buildLocalFileUrl(String storageKey) {
      String encodedKey = URLEncoder.encode(storageKey, StandardCharsets.UTF_8).replace("+", "%20").replace("%2F", "/");
      return "/uploads/" + encodedKey;
   }
}
