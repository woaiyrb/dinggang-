package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.XiumiProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiArticleItemRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiArticleSyncRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiCallbackRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiNotifyRequest;
import cn.edu.hebtu.publicity.entity.enums.ArticleStatus;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.pojo.XiumiSession;
import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.XiumiBindUrlVO;
import cn.edu.hebtu.publicity.entity.vo.XiumiImageUploadVO;
import cn.edu.hebtu.publicity.entity.vo.XiumiSessionVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.CategoryMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.XiumiSessionMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.service.FileStorageService.UploadResult;
import cn.edu.hebtu.publicity.service.XiumiService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 秀米编辑接入。
 */
@Service
@RequiredArgsConstructor
public class XiumiServiceImpl implements XiumiService {

    private final XiumiSessionMapper xiumiSessionMapper;

    private final ArticleMapper articleMapper;

    private final CategoryMapper categoryMapper;

    private final TeamMapper teamMapper;

    private final ContentGuardService contentGuardService;

    private final XiumiProperties xiumiProperties;

    private final FileStorageService fileStorageService;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    private static final int TYPE_IMAGE_TEXT = 1;

    @Override
    @Transactional
    public XiumiSessionVO createSession(Long articleId) {
        CurrentUser currentUser = UserContext.requireCurrentUser();
        if (articleId == null || articleId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
        }
        Article article = articleMapper.selectMineById(articleId, currentUser.getUserId());
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
        ArticleStatus status = ArticleStatus.of(article.getStatus());
        if (status == null || !status.isEditable()) {
            throw new BusinessException(ResultCode.CONFLICT, "当前稿件状态不可接入秀米编辑");
        }
        XiumiSession session = new XiumiSession();
        session.setArticleId(articleId);
        session.setUserId(currentUser.getUserId());
        session.setSessionKey(UUID.randomUUID().toString().replace("-", ""));
        session.setStatus(0);
        xiumiSessionMapper.insert(session);
        return new XiumiSessionVO(articleId, session.getSessionKey());
    }

    @Override
    public XiumiBindUrlVO getBindUrl() {
        CurrentUser currentUser = UserContext.requireCurrentUser();
        String partnerUserId = String.valueOf(currentUser.getUserId());
        if (!StringUtils.hasText(xiumiProperties.getBindUrl())
            || !StringUtils.hasText(xiumiProperties.getSecret())) {
            return new XiumiBindUrlVO(null, partnerUserId);
        }
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = UUID.randomUUID().toString().replace("-", "");
        String signature = generateSignature(partnerUserId, xiumiProperties.getSecret(), timestamp, nonce);

        StringBuilder sb = new StringBuilder(xiumiProperties.getBindUrl());
        sb.append(xiumiProperties.getBindUrl().contains("?") ? "&" : "?");
        sb.append("signature=").append(URLEncoder.encode(signature, StandardCharsets.UTF_8));
        sb.append("&timestamp=").append(URLEncoder.encode(timestamp, StandardCharsets.UTF_8));
        sb.append("&nonce=").append(URLEncoder.encode(nonce, StandardCharsets.UTF_8));
        sb.append("&partner_user_id=").append(URLEncoder.encode(partnerUserId, StandardCharsets.UTF_8));
        if (StringUtils.hasText(xiumiProperties.getAppId())) {
            sb.append("&appid=").append(URLEncoder.encode(xiumiProperties.getAppId(), StandardCharsets.UTF_8));
        }
        String bindName = currentUser.getUsername();
        if (StringUtils.hasText(bindName)) {
            sb.append("&bind_name=").append(URLEncoder.encode(bindName, StandardCharsets.UTF_8));
        }
        return new XiumiBindUrlVO(sb.toString(), partnerUserId);
    }

    /**
     * 生成秀米绑定签名：对 [partner_user_id, secret, timestamp, nonce] 排序后拼接，做两次 MD5。
     */
    private String generateSignature(String partnerUserId, String secret, String timestamp, String nonce) {
        String[] arr = {partnerUserId, secret, timestamp, nonce};
        Arrays.sort(arr);
        String joined = String.join("", arr);
        String firstMd5 = md5Hex(joined);
        return md5Hex(firstMd5);
    }

    private String md5Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("MD5 algorithm not available", exception);
        }
    }

    @Override
    @Transactional
    public void handleCallback(XiumiCallbackRequest request) {
        if (request == null || !StringUtils.hasText(request.getSessionKey())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "秀米会话不能为空");
        }
        XiumiSession session = xiumiSessionMapper.selectBySessionKey(request.getSessionKey());
        if (session == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "秀米会话不存在");
        }
        String html = StringUtils.hasText(request.getContent()) ? request.getContent() : request.getHtml();
        ContentCheckRequest checkRequest = new ContentCheckRequest();
        checkRequest.setTitle(request.getTitle());
        checkRequest.setContent(html);
        ContentCheckResult result = contentGuardService.checkBasic(checkRequest);
        articleMapper.updateContentFromXiumi(
            session.getArticleId(),
            request.getTitle(),
            result.getCleanedContent(),
            request.getCoverUrl()
        );
        xiumiSessionMapper.markCallback(session.getId(), request.getXiumiId(), toPayload(request));
    }

    @Override
    @Transactional
    public void syncArticles(String authorization, String partnerUserId, XiumiArticleSyncRequest request) {
        verifyAuthorization(authorization);
        Long userId = resolvePartnerUserId(partnerUserId);
        if (request == null || request.getArticles() == null || request.getArticles().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "articles cannot be empty");
        }
        for (XiumiArticleItemRequest item : request.getArticles()) {
            syncArticle(userId, item, toPayload(request));
        }
    }

    @Override
    public XiumiImageUploadVO uploadImage(String authorization, String partnerUserId, MultipartFile file) {
        verifyAuthorization(authorization);
        resolvePartnerUserId(partnerUserId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "img-upload cannot be empty");
        }
        UploadResult uploadResult = fileStorageService.upload(file, "xiumi-image");
        return new XiumiImageUploadVO(uploadResult.fileUrl());
    }

    @Override
    public void handleNotify(String authorization, XiumiNotifyRequest request) {
        verifyAuthorization(authorization);
        if (request == null || !StringUtils.hasText(request.getType())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "notify type cannot be empty");
        }
    }

    private void syncArticle(Long userId, XiumiArticleItemRequest item, String payload) {
        if (item == null || item.getArticleId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "article_id cannot be empty");
        }
        String html = item.getDescription();
        ContentCheckRequest checkRequest = new ContentCheckRequest();
        checkRequest.setTitle(item.getTitle());
        checkRequest.setContent(html);
        ContentCheckResult result = contentGuardService.checkBasic(checkRequest);

        Long localArticleId = resolveLocalArticleId(item.getArticleId());
        Article article = articleMapper.selectById(localArticleId);
        if (article == null) {
            article = buildSyncedDraft(localArticleId, userId, item, result.getCleanedContent());
            articleMapper.insertWithId(article);
            xiumiSessionMapper.insert(buildSyncedSession(localArticleId, userId, item.getArticleId(), payload));
            return;
        }
        articleMapper.updateContentFromXiumi(
            localArticleId,
            item.getTitle(),
            result.getCleanedContent(),
            item.getPicurl()
        );
        if (xiumiSessionMapper.markSyncedByArticleId(localArticleId, String.valueOf(item.getArticleId()), payload) == 0) {
            xiumiSessionMapper.insert(buildSyncedSession(localArticleId, userId, item.getArticleId(), payload));
        }
    }

    private Article buildSyncedDraft(
        Long articleId,
        Long userId,
        XiumiArticleItemRequest item,
        String cleanedContent
    ) {
        Article article = new Article();
        article.setId(articleId);
        article.setAuthorId(userId);
        article.setTeamId(resolveDefaultTeamId());
        article.setCategoryId(resolveDefaultCategoryId());
        article.setTitle(StringUtils.hasText(item.getTitle()) ? item.getTitle() : "Xiumi article " + item.getArticleId());
        article.setSummary(item.getSummary());
        article.setContent(cleanedContent);
        article.setType(TYPE_IMAGE_TEXT);
        article.setCoverUrl(item.getPicurl());
        article.setStatus(ArticleStatus.DRAFT.getCode());
        return article;
    }

    private XiumiSession buildSyncedSession(Long articleId, Long userId, Long xiumiArticleId, String payload) {
        XiumiSession session = new XiumiSession();
        session.setArticleId(articleId);
        session.setUserId(userId);
        session.setSessionKey(UUID.randomUUID().toString().replace("-", ""));
        session.setXiumiId(String.valueOf(xiumiArticleId));
        session.setCallbackPayload(payload);
        session.setStatus(2);
        return session;
    }

    private Long resolveLocalArticleId(Long xiumiArticleId) {
        XiumiSession session = xiumiSessionMapper.selectByXiumiId(String.valueOf(xiumiArticleId));
        return session == null ? xiumiArticleId : session.getArticleId();
    }

    private Long resolveDefaultCategoryId() {
        List<CategoryVO> categories = categoryMapper.selectActiveOptions();
        if (categories == null || categories.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "please create an active category first");
        }
        return categories.get(0).getId();
    }

    private Long resolveDefaultTeamId() {
        List<TeamVO> teams = teamMapper.selectActiveOptions();
        if (teams == null || teams.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "please create an active team first");
        }
        return teams.get(0).getId();
    }

    private Long resolvePartnerUserId(String partnerUserId) {
        if (!StringUtils.hasText(partnerUserId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "partner_user_id cannot be empty");
        }
        try {
            return Long.parseLong(partnerUserId);
        } catch (NumberFormatException exception) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "partner_user_id must be a user id");
        }
    }

    private void verifyAuthorization(String authorization) {
        if (!StringUtils.hasText(xiumiProperties.getSecret())) {
            return;
        }
        String expected = "secret " + xiumiProperties.getSecret();
        if (!expected.equals(authorization)) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "invalid Xiumi authorization");
        }
    }

    private String toPayload(XiumiCallbackRequest request) {
        try {
            return jsonMapper.writeValueAsString(request);
        } catch (JacksonException exception) {
            return "{}";
        }
    }

    private String toPayload(XiumiArticleSyncRequest request) {
        try {
            return jsonMapper.writeValueAsString(request);
        } catch (JacksonException exception) {
            return "{}";
        }
    }
}
