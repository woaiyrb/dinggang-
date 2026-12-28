package cn.edu.hebtu.publicity.controller;

import cn.edu.hebtu.publicity.service.IPdfManualService;
import cn.edu.hebtu.publicity.service.SafeUploadResourceService;
import java.util.Locale;
import lombok.Generated;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PublicUploadController {
   private final SafeUploadResourceService files;
   private final IPdfManualService manuals;

   @GetMapping({"/uploads/{*storageKey}"})
   public ResponseEntity<Resource> read(@PathVariable("storageKey") String capturedKey) {
      String key = capturedKey.startsWith("/") ? capturedKey.substring(1) : capturedKey;
      this.files.canonicalUrl(key);
      if (key.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
         IPdfManualService.PdfManualFile file = this.manuals.getPublishedManualFileByStorageKey(key);
         return PdfHttpResponse.inline(file);
      } else {
         Resource resource = this.files.readImage(key);
         return ((ResponseEntity.BodyBuilder)((ResponseEntity.BodyBuilder)ResponseEntity.ok().contentType(MediaType.parseMediaType(this.files.imageContentType(key))).cacheControl(CacheControl.noCache())).header("X-Content-Type-Options", new String[]{"nosniff"})).body(resource);
      }
   }

   @Generated
   public PublicUploadController(final SafeUploadResourceService files, final IPdfManualService manuals) {
      this.files = files;
      this.manuals = manuals;
   }
}
