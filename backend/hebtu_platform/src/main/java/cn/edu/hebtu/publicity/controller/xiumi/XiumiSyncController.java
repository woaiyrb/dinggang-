package cn.edu.hebtu.publicity.controller.xiumi;

import cn.edu.hebtu.publicity.entity.dto.XiumiArticleSyncRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiNotifyRequest;
import cn.edu.hebtu.publicity.entity.vo.XiumiApiResponse;
import cn.edu.hebtu.publicity.entity.vo.XiumiImageUploadVO;
import cn.edu.hebtu.publicity.service.XiumiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Callback endpoints required by Xiumi enterprise sync.
 */
@RestController
@RequestMapping("/xiumi")
@RequiredArgsConstructor
public class XiumiSyncController {

    private final XiumiService xiumiService;

    @PostMapping("/articles")
    public XiumiApiResponse<Void> syncArticles(
        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
        @RequestParam("partner_user_id") String partnerUserId,
        @RequestBody XiumiArticleSyncRequest request
    ) {
        xiumiService.syncArticles(authorization, partnerUserId, request);
        return XiumiApiResponse.success();
    }

    @PostMapping("/images")
    public XiumiApiResponse<XiumiImageUploadVO> uploadImage(
        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
        @RequestParam("partner_user_id") String partnerUserId,
        @RequestPart("img-upload") MultipartFile file
    ) {
        return XiumiApiResponse.success(xiumiService.uploadImage(authorization, partnerUserId, file));
    }

    @PostMapping("/notify")
    public XiumiApiResponse<Void> notify(
        @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
        @RequestBody XiumiNotifyRequest request
    ) {
        xiumiService.handleNotify(authorization, request);
        return XiumiApiResponse.success();
    }
}
