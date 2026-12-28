package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.utils.ImageFileTypeDetector;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

@Service
public class SafeUploadResourceService {
   private static final Map<String, String> IMAGE_TYPES = Map.of("jpg", "image/jpeg", "jpeg", "image/jpeg", "png", "image/png", "gif", "image/gif", "webp", "image/webp");
   private final Path uploadRoot;

   public SafeUploadResourceService(@Value("${app.upload.dir:${user.dir}/uploads}") String uploadDir) {
      this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
   }

   public String canonicalUrl(String storageKey) {
      this.validateKey(storageKey);
      return "/uploads/" + storageKey;
   }

   public Resource readPdf(String storageKey) {
      if (!"pdf".equals(this.extension(storageKey))) {
         throw this.unavailable();
      } else {
         Path file = this.resolveExisting(storageKey);

         try {
            InputStream input = Files.newInputStream(file);

            try {
               if (!"%PDF-".equals(new String(input.readNBytes(5), StandardCharsets.US_ASCII))) {
                  throw this.unavailable();
               }
            } catch (Throwable var7) {
               if (input != null) {
                  try {
                     input.close();
                  } catch (Throwable var6) {
                     var7.addSuppressed(var6);
                  }
               }

               throw var7;
            }

            if (input != null) {
               input.close();
            }
         } catch (IOException var8) {
            throw this.unavailable();
         }

         return new FileSystemResource(file);
      }
   }

   public Resource readImage(String storageKey) {
      String expectedType = (String)IMAGE_TYPES.get(this.extension(storageKey));
      if (expectedType == null) {
         throw this.unavailable();
      } else {
         Path file = this.resolveExisting(storageKey);

         try {
            InputStream input = Files.newInputStream(file);

            try {
               if (!expectedType.equals(ImageFileTypeDetector.detect(input.readNBytes(16)))) {
                  throw this.unavailable();
               }
            } catch (Throwable var8) {
               if (input != null) {
                  try {
                     input.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (input != null) {
               input.close();
            }
         } catch (IOException var9) {
            throw this.unavailable();
         }

         return new FileSystemResource(file);
      }
   }

   public String imageContentType(String storageKey) {
      String type = (String)IMAGE_TYPES.get(this.extension(storageKey));
      if (type == null) {
         throw this.unavailable();
      } else {
         return type;
      }
   }

   private Path resolveExisting(String storageKey) {
      this.validateKey(storageKey);

      try {
         Path realRoot = this.uploadRoot.toRealPath();
         Path candidate = realRoot.resolve(storageKey).normalize();
         if (!candidate.startsWith(realRoot)) {
            throw this.unavailable();
         } else {
            Path realFile = candidate.toRealPath();
            if (realFile.startsWith(realRoot) && Files.isRegularFile(realFile, new LinkOption[0]) && Files.isReadable(realFile)) {
               return realFile;
            } else {
               throw this.unavailable();
            }
         }
      } catch (SecurityException | IOException var5) {
         throw this.unavailable();
      }
   }

   private String extension(String storageKey) {
      this.validateKey(storageKey);
      int lastDot = storageKey.lastIndexOf(46);
      return lastDot >= storageKey.lastIndexOf(47) && lastDot >= 0 ? storageKey.substring(lastDot + 1).toLowerCase(Locale.ROOT) : "";
   }

   private void validateKey(String storageKey) {
      if (storageKey != null && !storageKey.isBlank() && storageKey.length() <= 500 && storageKey.matches("[A-Za-z0-9_-]+(?:/[A-Za-z0-9_.-]+)*\\.[A-Za-z0-9]+")) {
         for(String segment : storageKey.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
               throw this.unavailable();
            }
         }

      } else {
         throw this.unavailable();
      }
   }

   private BusinessException unavailable() {
      return new BusinessException(ResultCode.NOT_FOUND, "File not found");
   }
}
