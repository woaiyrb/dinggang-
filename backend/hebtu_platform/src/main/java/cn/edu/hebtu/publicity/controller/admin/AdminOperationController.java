package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.OperationLogVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IAdminOperationService;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台运营接口。
 */
@RestController
@RequiredArgsConstructor
public class AdminOperationController {

    private final IAdminOperationService adminOperationService;

    @GetMapping("/admin/logs/operations")
    public Result<PageVO<OperationLogVO>> pageLogs(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "keyword", required = false) String keyword
    ) {
        return Result.success(adminOperationService.pageLogs(pageNo, pageSize, keyword));
    }

    @GetMapping("/admin/export/articles")
    public ResponseEntity<Resource> exportArticles() {
        return download(adminOperationService.exportArticles(), "articles.csv");
    }

    @GetMapping("/admin/export/audits")
    public ResponseEntity<Resource> exportAudits() {
        return download(adminOperationService.exportAudits(), "audit-records.csv");
    }

    private ResponseEntity<Resource> download(Resource resource, String fileName) {
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build()
                .toString())
            .body(resource);
    }
}
