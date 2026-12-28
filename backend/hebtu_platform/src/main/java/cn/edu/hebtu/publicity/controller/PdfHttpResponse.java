package cn.edu.hebtu.publicity.controller;

import cn.edu.hebtu.publicity.service.IPdfManualService;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class PdfHttpResponse {
   private PdfHttpResponse() {
   }

   public static ResponseEntity<Resource> inline(IPdfManualService.PdfManualFile file) {
      String name = file.fileName() == null ? "manual.pdf" : file.fileName();
      name = name.replace('\\', '_').replace('/', '_').replaceAll("\\p{Cntrl}", "_");
      if (name.length() > 200) {
         name = name.substring(0, 200) + ".pdf";
      }

      return ((ResponseEntity.BodyBuilder)((ResponseEntity.BodyBuilder)((ResponseEntity.BodyBuilder)ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).cacheControl(CacheControl.noStore())).header("X-Content-Type-Options", new String[]{"nosniff"})).header("Content-Disposition", new String[]{ContentDisposition.inline().filename(name, StandardCharsets.UTF_8).build().toString()})).body(file.resource());
   }
}
