package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.ArticleAnnotationCreateRequest;
import cn.edu.hebtu.publicity.entity.pojo.ArticleAnnotation;
import cn.edu.hebtu.publicity.entity.vo.ArticleAnnotationVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleAnnotationMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IArticleAnnotationService;
import cn.edu.hebtu.publicity.service.PermissionService;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ArticleAnnotationServiceImpl implements IArticleAnnotationService {

    private static final int MAX_QUOTE_LENGTH = 500;
    private static final int MAX_CONTENT_LENGTH = 1000;
    private static final int MAX_PAGE_SIZE = 100;

    private final ArticleAnnotationMapper articleAnnotationMapper;

    private final SensitiveAiCheckService sensitiveAiCheckService;

    private final PermissionService permissionService;

    @Override
    public PageVO<ArticleAnnotationVO> listAnnotations(Long articleId, Integer pageNo, Integer pageSize) {
        requireArticleId(articleId);
        requirePublishedArticle(articleId);

        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;

        List<ArticleAnnotationVO> items = articleAnnotationMapper.selectPage(articleId, offset, safePageSize);
        Long total = articleAnnotationMapper.selectCount(articleId);
        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    @Transactional
    public Long createAnnotation(Long articleId, Long userId, ArticleAnnotationCreateRequest request) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "划线评论不能为空");
        }

        String quoteText = normalizeRequired(request.getQuoteText(), "划线原文不能为空", MAX_QUOTE_LENGTH);
        String content = normalizeRequired(request.getContent(), "划线评论不能为空", MAX_CONTENT_LENGTH);
        ensureSafe(quoteText, content);

        ArticleAnnotation annotation = new ArticleAnnotation();
        annotation.setArticleId(articleId);
        annotation.setUserId(userId);
        annotation.setQuoteText(quoteText);
        annotation.setContent(content);
        annotation.setAnchorKey(normalizeOptional(request.getAnchorKey(), 128));
        annotation.setStartOffset(request.getStartOffset());
        annotation.setEndOffset(request.getEndOffset());
        annotation.setStatus(1);

        articleAnnotationMapper.insert(annotation);
        return annotation.getId();
    }

    @Override
    @Transactional
    public void deleteAnnotation(Long articleId, Long annotationId, Long userId, boolean allowManageAll) {
        if (allowManageAll) {
            permissionService.requireAdmin();
        }
        requireArticleId(articleId);
        requireAnnotationId(annotationId);
        requireUserId(userId);
        requirePublishedArticle(articleId);

        ArticleAnnotation annotation = articleAnnotationMapper.selectById(annotationId);
        if (annotation == null || !articleId.equals(annotation.getArticleId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "划线评论不存在");
        }
        if (!allowManageAll && !userId.equals(annotation.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "只能删除自己的划线评论");
        }
        articleAnnotationMapper.deleteById(annotationId);
    }

    private String normalizeRequired(String value, String emptyMessage, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, emptyMessage);
        }
        String text = value.trim();
        if (text.length() > maxLength) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "内容不能超过 " + maxLength + " 字");
        }
        return text;
    }

    private String normalizeOptional(String value, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        return text.length() <= maxLength ? text : text.substring(0, maxLength);
    }

    private void ensureSafe(String quoteText, String content) {
        var issues = sensitiveAiCheckService.check(quoteText + "\n" + content);
        if (!issues.isEmpty()) {
            throw new BusinessException(
                ResultCode.BAD_REQUEST,
                "划线评论命中审核规则，相关内容：" + issues.get(0).getText() + "，请修改后再提交"
            );
        }
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 50;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private void requireArticleId(Long articleId) {
        if (articleId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
        }
    }

    private void requireAnnotationId(Long annotationId) {
        if (annotationId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "划线评论 ID 不能为空");
        }
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不能为空");
        }
    }

    private void requirePublishedArticle(Long articleId) {
        if (articleAnnotationMapper.countPublishedArticle(articleId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "已发布稿件不存在");
        }
    }
}
