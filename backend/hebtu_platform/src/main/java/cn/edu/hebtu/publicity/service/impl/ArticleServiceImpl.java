package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ArticleAssetRequest;
import cn.edu.hebtu.publicity.entity.dto.ArticleSaveRequest;
import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.enums.ArticleStatus;
import cn.edu.hebtu.publicity.entity.enums.CheckType;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.pojo.ArticleAsset;
import cn.edu.hebtu.publicity.entity.pojo.BusCategory;
import cn.edu.hebtu.publicity.entity.pojo.AuditRecord;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetUploadVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.ArticleVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.CategoryMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.mapper.ArticleAuditMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ArticleService;
import cn.edu.hebtu.publicity.service.ArticleAiReviewService;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.service.FileStorageService.UploadResult;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * 实习生投稿草稿到提交审核前的主流程。
 */
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    private static final int TYPE_IMAGE_TEXT = 1;
    private static final int TYPE_VIDEO = 2;
    private static final int ASSET_IMAGE = 1;
    private static final int ASSET_VIDEO = 2;
    private static final int MAX_VIDEO_DURATION_SECONDS = 10 * 60;
    private static final int MAX_TITLE_LENGTH = 30;
    private static final int DEFAULT_PAGE_NO = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final ArticleMapper articleMapper;

    private final CategoryMapper categoryMapper;

    private final UserMapper userMapper;

    private final TeamMapper teamMapper;

    private final ContentGuardService contentGuardService;

    private final ArticleAiReviewService articleAiReviewService;

    private final FileStorageService fileStorageService;

    private final ArticleAuditMapper articleAuditMapper;

    private final cn.edu.hebtu.publicity.mapper.ArticlePublishMapper articlePublishMapper;

    private final cn.edu.hebtu.publicity.utils.WechatMpUtils wechatMpUtils;

    private final JsonMapper jsonMapper = JsonMapper.builder().build();

    @Override
    @Transactional
    public Long saveArticle(ArticleSaveRequest request) {
        CurrentUser currentUser = requireCurrentUser();
        validateSaveRequest(request);
        boolean submitting = Boolean.TRUE.equals(request.getIsSubmit());
        ContentCheckResult checkResult = checkForSave(request);
        if (submitting || request.getType() == TYPE_VIDEO) ensureNoBlockingIssues(checkResult);

        Article article = buildArticle(null, currentUser, request, checkResult.getCleanedContent());
        if (submitting) {
            article.setStatus(ArticleStatus.AI_REVIEWING.getCode());
        }
        articleMapper.insert(article);
        replaceAssets(article.getId(), request.getAssets());

        if (submitting) {
            articleMapper.updateStatus(article.getId(), currentUser.getUserId(), ArticleStatus.AI_REVIEWING.getCode());
            articleMapper.deleteDraftRecord(article.getId());
            triggerAiReviewAfterCommit(article.getId());
        } else {
            articleMapper.upsertDraft(article.getId(), currentUser.getUserId(), toSnapshot(request));
        }
        return article.getId();
    }

    @Override
    @Transactional
    public void updateArticle(Long articleId, ArticleSaveRequest request) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        validateSaveRequest(request);
        Article existing = requireMineArticle(articleId, currentUser.getUserId());
        ArticleStatus status = ArticleStatus.of(existing.getStatus());
        if (status == null || !status.isEditable()) {
            throw new BusinessException(ResultCode.CONFLICT, "当前稿件状态不可编辑");
        }

        boolean submitting = Boolean.TRUE.equals(request.getIsSubmit());
        ContentCheckResult checkResult = checkForSave(request);
        if (submitting || request.getType() == TYPE_VIDEO) ensureNoBlockingIssues(checkResult);
        Article article = buildArticle(articleId, currentUser, request, checkResult.getCleanedContent());
        article.setStatus(submitting
            ? ArticleStatus.AI_REVIEWING.getCode()
            : ArticleStatus.DRAFT.getCode());
        if (articleMapper.updateDraft(article) == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "稿件状态已变化，请刷新后重试");
        }
        replaceAssets(articleId, request.getAssets());

        if (submitting) {
            articleMapper.updateStatus(articleId, currentUser.getUserId(), ArticleStatus.AI_REVIEWING.getCode());
            articleMapper.deleteDraftRecord(articleId);
            triggerAiReviewAfterCommit(articleId);
        } else {
            articleMapper.upsertDraft(articleId, currentUser.getUserId(), toSnapshot(request));
        }
    }

    @Override
    @Transactional
    public void submitArticle(Long articleId) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        Article article = requireMineArticle(articleId, currentUser.getUserId());
        validateSubmissionFields(article.getTitle(), article.getContent(), article.getCategoryId());
        if (titleLength(article.getTitle()) > MAX_TITLE_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标题最多30个字，请编辑后再提交");
        }
        ArticleStatus status = ArticleStatus.of(article.getStatus());
        if (status == null || !status.isEditable()) {
            throw new BusinessException(ResultCode.CONFLICT, "当前稿件状态不可提交审核");
        }
        Long teamId = resolveTeamId(currentUser);
        if (!java.util.Objects.equals(teamId, article.getTeamId())
                && articleMapper.updateSubmissionTeam(articleId, currentUser.getUserId(), teamId) == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "稿件状态已变化，请刷新后重试");
        }
        ContentCheckResult result = checkContentForArticle(article);
        ensureNoBlockingIssues(result);
        articleMapper.updateContentFromXiumi(articleId, null, result.getCleanedContent(), null);
        articleMapper.updateStatus(articleId, currentUser.getUserId(), ArticleStatus.AI_REVIEWING.getCode());
        articleMapper.deleteDraftRecord(articleId);
        triggerAiReviewAfterCommit(articleId);
    }

    @Override
    @Transactional
    public void withdrawArticle(Long articleId) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        Article article = requireMineArticle(articleId, currentUser.getUserId());
        ArticleStatus status = ArticleStatus.of(article.getStatus());
        boolean canWithdraw = status == ArticleStatus.AI_REVIEWING
            || ArticleStatus.isManualReviewing(article.getStatus());
        if (!canWithdraw) {
            throw new BusinessException(ResultCode.CONFLICT, "当前稿件状态不支持撤销");
        }
        articleMapper.updateStatus(articleId, currentUser.getUserId(), ArticleStatus.DRAFT.getCode());

        AuditRecord record = new AuditRecord();
        record.setArticleId(articleId);
        record.setAuditorId(currentUser.getUserId());
        record.setAuditStep(status == ArticleStatus.AI_REVIEWING ? 0 : status.getCode());
        record.setAction(4); // 撤销退回
        record.setFromStatus(article.getStatus());
        record.setToStatus(ArticleStatus.DRAFT.getCode());
        record.setComment("作者主动撤销退回至草稿箱");
        articleAuditMapper.insertAuditRecord(record);
    }

    @Override
    public ArticleVO getMineArticle(Long articleId) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        ArticleVO article = articleMapper.selectMineVoById(articleId, currentUser.getUserId());
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
        fillAssets(article);
        checkAndCompensateWechatUrl(article);
        return article;
    }

    @Override
    public ArticleVO getVisibleOrMineArticle(Long articleId, Long currentUserId) {
        requireId(articleId, "稿件 ID 不能为空");
        ArticleVO article = articleMapper.selectVisibleVoById(articleId, currentUserId);
        if (article == null && currentUserId != null) {
            article = articleMapper.selectMineVoById(articleId, currentUserId);
        }
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
        fillAssets(article);
        checkAndCompensateWechatUrl(article);
        return article;
    }

    private void checkAndCompensateWechatUrl(ArticleVO article) {
        // If it's published, but externalUrl is empty
        if (article != null && Integer.valueOf(7).equals(article.getStatus()) && !StringUtils.hasText(article.getExternalUrl())) {
            String publishId = articlePublishMapper.selectWechatPublishId(article.getId());
            if (StringUtils.hasText(publishId)) {
                String fetchedUrl = wechatMpUtils.getArticleUrlNow(publishId);
                if (StringUtils.hasText(fetchedUrl)) {
                    article.setExternalUrl(fetchedUrl);
                    // Update in database
                    articlePublishMapper.publishArticle(article.getId(), fetchedUrl);
                }
            }
        }
    }

    @Override
    public PageVO<ArticleVO> listMineArticles(Integer pageNo, Integer pageSize, Integer status, String keyword, Long categoryId, String startDate, String endDate) {
        CurrentUser currentUser = requireCurrentUser();
        int normalizedPageNo = normalizePageNo(pageNo);
        int normalizedPageSize = normalizePageSize(pageSize);
        List<ArticleVO> articles = articleMapper.selectMinePage(
            currentUser.getUserId(),
            status,
            keyword,
            categoryId,
            startDate,
            endDate,
            offset(normalizedPageNo, normalizedPageSize),
            normalizedPageSize
        );
        articles.forEach(this::fillAssets);
        long total = articleMapper.countMinePage(currentUser.getUserId(), status, keyword, categoryId, startDate, endDate);
        return new PageVO<>(articles, normalizedPageNo, normalizedPageSize, total);
    }

    @Override
    public PageVO<ArticleVO> listDrafts(Integer pageNo, Integer pageSize) {
        CurrentUser currentUser = requireCurrentUser();
        int normalizedPageNo = normalizePageNo(pageNo);
        int normalizedPageSize = normalizePageSize(pageSize);
        List<ArticleVO> articles = articleMapper.selectDraftPage(
            currentUser.getUserId(),
            offset(normalizedPageNo, normalizedPageSize),
            normalizedPageSize
        );
        articles.forEach(this::fillAssets);
        long total = articleMapper.countDraftPage(currentUser.getUserId());
        return new PageVO<>(articles, normalizedPageNo, normalizedPageSize, total);
    }

    @Override
    @Transactional
    public void deleteDraft(Long articleId) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        if (articleMapper.deleteDraft(articleId, currentUser.getUserId()) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "草稿不存在或不可删除");
        }
        articleMapper.deleteDraftRecord(articleId);
    }

    @Override
    @Transactional
    public void deleteMineArticle(Long articleId) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        Article article = requireMineArticle(articleId, currentUser.getUserId());
        ArticleStatus status = ArticleStatus.of(article.getStatus());
        boolean canDelete = status == ArticleStatus.DRAFT
            || status == ArticleStatus.REJECTED
            || status == ArticleStatus.RETURNED;
        if (!canDelete) {
            throw new BusinessException(ResultCode.CONFLICT, "当前稿件状态不支持删除，请先撤回后再删除");
        }
        articleMapper.deleteAssets(articleId);
        articleMapper.deleteDraftRecord(articleId);
        if (articleMapper.deleteMineArticle(articleId, currentUser.getUserId()) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在或不可删除");
        }
    }

    @Override
    @Transactional
    public void pinMineArticle(Long articleId, Boolean pinned) {
        CurrentUser currentUser = requireCurrentUser();
        requireId(articleId, "稿件 ID 不能为空");
        requireMineArticle(articleId, currentUser.getUserId());
        if (articleMapper.updatePinned(articleId, currentUser.getUserId(), Boolean.TRUE.equals(pinned)) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
    }

    @Override
    public ArticleAssetUploadVO uploadImage(MultipartFile file) {
        return uploadArticleImage(file, "article-image");
    }

    @Override
    public ArticleAssetUploadVO uploadCover(MultipartFile file) {
        return uploadArticleImage(file, "article-cover");
    }

    private ArticleAssetUploadVO uploadArticleImage(MultipartFile file, String bizType) {
        validateImageFile(file);
        UploadResult uploadResult = fileStorageService.upload(file, bizType);
        return new ArticleAssetUploadVO(
            ASSET_IMAGE,
            uploadResult.fileUrl(),
            uploadResult.fileName(),
            uploadResult.originalName(),
            uploadResult.fileSize(),
            uploadResult.storageKey()
        );
    }

    private ContentCheckResult checkForSave(ArticleSaveRequest request) {
        ContentCheckRequest checkRequest = new ContentCheckRequest();
        checkRequest.setTitle(request.getTitle());
        checkRequest.setContent(request.getContent());
        checkRequest.setCategoryId(request.getCategoryId());
        ContentCheckResult result = checkBasicContent(checkRequest);
        addVideoDurationIssues(result, request.getType(), request.getVideoDurationSeconds(), request.getAssets());
        return result;
    }

    private ContentCheckResult checkContentForArticle(Article article) {
        ContentCheckRequest request = new ContentCheckRequest();
        request.setTitle(article.getTitle());
        request.setContent(article.getContent());
        request.setCategoryId(article.getCategoryId());
        ContentCheckResult result = checkBasicContent(request);
        addVideoDurationIssues(
            result,
            article.getType(),
            article.getVideoDurationSeconds(),
            articleMapper.selectAssets(article.getId()).stream()
                .map(this::toAssetRequest)
                .toList()
        );
        return result;
    }

    private ContentCheckResult checkBasicContent(ContentCheckRequest request) {
        return contentGuardService.checkBasic(request);
    }

    private void ensureNoBlockingIssues(ContentCheckResult result) {
        if (result == null || result.getIssues() == null) {
            return;
        }
        boolean hasBlockingIssue = result.getIssues().stream()
            .anyMatch(issue -> issue.getType() == CheckType.REQUIRED_FIELD
                || issue.getType() == CheckType.VIDEO_DURATION);
        if (hasBlockingIssue) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "内容检查未通过，请按提示修改后再提交");
        }
    }

    private void addVideoDurationIssues(
        ContentCheckResult result,
        Integer type,
        Integer videoDurationSeconds,
        List<ArticleAssetRequest> assets
    ) {
        if (type == null || type != TYPE_VIDEO) {
            return;
        }
        Integer duration = videoDurationSeconds;
        if (duration == null && assets != null) {
            duration = assets.stream()
                .filter(asset -> asset != null && Integer.valueOf(ASSET_VIDEO).equals(asset.getAssetType()))
                .map(ArticleAssetRequest::getDurationSeconds)
                .filter(value -> value != null)
                .findFirst()
                .orElse(null);
        }
        if (duration == null || duration <= 0) {
            result.addIssue(new ContentCheckIssueVO(CheckType.VIDEO_DURATION, "视频时长不能为空", null, null, null));
        } else if (duration > MAX_VIDEO_DURATION_SECONDS) {
            result.addIssue(new ContentCheckIssueVO(CheckType.VIDEO_DURATION, "视频时长不能超过 10 分钟", String.valueOf(duration), null, null));
        }
    }

    private Article buildArticle(Long articleId, CurrentUser currentUser, ArticleSaveRequest request, String cleanedContent) {
        Article article = new Article();
        article.setId(articleId);
        article.setAuthorId(currentUser.getUserId());
        article.setTeamId(resolveTeamId(currentUser));
        article.setCategoryId(request.getCategoryId());
        article.setTitle(request.getTitle() == null ? "" : request.getTitle().trim());
        article.setSummary(normalizeText(request.getSummary()));
        article.setContent(cleanedContent);
        article.setType(request.getType());
        article.setVideoUrl(normalizeText(request.getVideoUrl()));
        article.setCoverUrl(normalizeText(request.getCoverUrl()));
        article.setVideoDurationSeconds(resolveVideoDuration(request));
        article.setStatus(ArticleStatus.DRAFT.getCode());
        return article;
    }

    private Long resolveTeamId(CurrentUser currentUser) {
        UserVO databaseUser = userMapper.selectUserVoById(currentUser.getUserId());
        if (databaseUser == null || !Integer.valueOf(1).equals(databaseUser.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号不存在或已停用");
        }
        if (RoleCode.isStudent(databaseUser.getRoleCode())) {
            var team = databaseUser.getTeamId() == null ? null : teamMapper.selectById(databaseUser.getTeamId());
            if (team == null || !Integer.valueOf(1).equals(team.getStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "请联系负责教师绑定有效分队后再投稿");
            }
            return team.getId();
        }
        if (currentUser.getTeamId() != null) {
            return currentUser.getTeamId();
        }
        SysUser user = userMapper.selectById(currentUser.getUserId());
        if (user != null && user.getTeamId() != null) {
            return user.getTeamId();
        }
        return teamMapper.selectActiveOptions().stream()
            .map(TeamVO::getId)
            .findFirst()
            .orElseThrow(() -> new BusinessException(ResultCode.BAD_REQUEST, "请先创建可用分队"));
    }

    private Integer resolveVideoDuration(ArticleSaveRequest request) {
        if (request.getVideoDurationSeconds() != null) {
            return request.getVideoDurationSeconds();
        }
        if (request.getAssets() == null) {
            return null;
        }
        return request.getAssets().stream()
            .filter(asset -> asset != null && Integer.valueOf(ASSET_VIDEO).equals(asset.getAssetType()))
            .map(ArticleAssetRequest::getDurationSeconds)
            .filter(value -> value != null)
            .findFirst()
            .orElse(null);
    }

    private void replaceAssets(Long articleId, List<ArticleAssetRequest> assets) {
        articleMapper.deleteAssets(articleId);
        if (assets == null || assets.isEmpty()) {
            return;
        }
        int index = 0;
        for (ArticleAssetRequest request : assets) {
            if (request == null || !StringUtils.hasText(request.getUrl())) {
                continue;
            }
            ArticleAsset asset = new ArticleAsset();
            asset.setArticleId(articleId);
            asset.setAssetType(request.getAssetType() == null ? ASSET_IMAGE : request.getAssetType());
            asset.setUrl(request.getUrl().trim());
            asset.setFileName(normalizeText(request.getFileName()));
            asset.setFileSize(request.getFileSize());
            asset.setDurationSeconds(request.getDurationSeconds());
            asset.setSortNo(request.getSortNo() == null ? index : request.getSortNo());
            articleMapper.insertAsset(asset);
            index++;
        }
    }

    private ArticleAssetRequest toAssetRequest(cn.edu.hebtu.publicity.entity.vo.ArticleAssetVO vo) {
        ArticleAssetRequest request = new ArticleAssetRequest();
        request.setAssetType(vo.getAssetType());
        request.setUrl(vo.getUrl());
        request.setFileName(vo.getFileName());
        request.setFileSize(vo.getFileSize());
        request.setDurationSeconds(vo.getDurationSeconds());
        request.setSortNo(vo.getSortNo());
        return request;
    }

    private Article requireMineArticle(Long articleId, Long authorId) {
        Article article = articleMapper.selectMineById(articleId, authorId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
        return article;
    }

    private CurrentUser requireCurrentUser() {
        CurrentUser currentUser = UserContext.requireCurrentUser();
        if (currentUser.getUserId() == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return currentUser;
    }

    private void validateSaveRequest(ArticleSaveRequest request) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件参数不能为空");
        }
        if (Boolean.TRUE.equals(request.getIsSubmit())) {
            validateSubmissionFields(request.getTitle(), request.getContent(), request.getCategoryId());
        } else {
            if (!StringUtils.hasText(request.getTitle()) && !StringUtils.hasText(request.getContent())
                && !StringUtils.hasText(request.getSummary()) && !StringUtils.hasText(request.getCoverUrl())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "请先填写草稿内容");
            }
            if (request.getCategoryId() != null) validateCategory(request.getCategoryId());
        }
        if (request.getTitle() != null && titleLength(request.getTitle()) > MAX_TITLE_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标题最多30个字");
        }
        if (request.getType() == null || (request.getType() != TYPE_IMAGE_TEXT && request.getType() != TYPE_VIDEO)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件类型只能为图文或视频");
        }
        if (request.getType() == TYPE_VIDEO && !StringUtils.hasText(request.getVideoUrl())) {
            boolean hasVideoAsset = request.getAssets() != null && request.getAssets().stream()
                .anyMatch(asset -> asset != null
                    && Integer.valueOf(ASSET_VIDEO).equals(asset.getAssetType())
                    && StringUtils.hasText(asset.getUrl()));
            if (!hasVideoAsset) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "视频稿件必须提供视频地址");
            }
        }
    }

    private void validateSubmissionFields(String title, String content, Long categoryId) {
        if (!StringUtils.hasText(title) || !StringUtils.hasText(content)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "提交前请补全标题和正文");
        }
        validateCategory(categoryId);
    }

    private void validateCategory(Long categoryId) {
        if (categoryId == null || categoryId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择分类");
        }
        BusCategory category = categoryMapper.selectById(categoryId);
        if (category == null || !Integer.valueOf(1).equals(category.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类不存在或已停用");
        }
    }

    private int titleLength(String title) {
        String trimmed = title.trim();
        return trimmed.codePointCount(0, trimmed.length());
    }

    private void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择图片文件");
        }
        String contentType = file.getContentType();
        String originalName = file.getOriginalFilename();
        boolean imageType = StringUtils.hasText(contentType)
            && contentType.toLowerCase(Locale.ROOT).startsWith("image/");
        boolean imageName = StringUtils.hasText(originalName)
            && originalName.toLowerCase(Locale.ROOT).matches(".*\\.(jpg|jpeg|png|gif|webp|bmp)$");
        if (!imageType && !imageName) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅支持上传图片文件");
        }
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, message);
        }
    }

    private String normalizeText(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return text.trim();
    }

    private int normalizePageNo(Integer pageNo) {
        if (pageNo == null || pageNo < 1) {
            return DEFAULT_PAGE_NO;
        }
        return pageNo;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private int offset(int pageNo, int pageSize) {
        return (pageNo - 1) * pageSize;
    }

    private void fillAssets(ArticleVO article) {
        article.setAssets(articleMapper.selectAssets(article.getId()));
    }

    private void triggerAiReviewAfterCommit(Long articleId) {
        if (articleId == null) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            articleAiReviewService.reviewArticleAsync(articleId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                articleAiReviewService.reviewArticleAsync(articleId);
            }
        });
    }

    private String toSnapshot(ArticleSaveRequest request) {
        try {
            return jsonMapper.writeValueAsString(request);
        } catch (JacksonException exception) {
            return "{}";
        }
    }
}
