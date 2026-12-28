package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.XiumiArticleSyncRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiCallbackRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiNotifyRequest;
import cn.edu.hebtu.publicity.entity.vo.XiumiBindUrlVO;
import cn.edu.hebtu.publicity.entity.vo.XiumiImageUploadVO;
import cn.edu.hebtu.publicity.entity.vo.XiumiSessionVO;
import org.springframework.web.multipart.MultipartFile;

public interface XiumiService {

    XiumiSessionVO createSession(Long articleId);

    void handleCallback(XiumiCallbackRequest request);

    XiumiBindUrlVO getBindUrl();

    void syncArticles(String authorization, String partnerUserId, XiumiArticleSyncRequest request);

    XiumiImageUploadVO uploadImage(String authorization, String partnerUserId, MultipartFile file);

    void handleNotify(String authorization, XiumiNotifyRequest request);
}
