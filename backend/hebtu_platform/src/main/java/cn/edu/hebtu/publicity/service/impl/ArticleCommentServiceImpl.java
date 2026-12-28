package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.pojo.Comment;
import cn.edu.hebtu.publicity.entity.vo.ArticleCommentVO;
import cn.edu.hebtu.publicity.entity.vo.LatestCommentVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleCommentMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IArticleCommentService;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 前台稿件评论服务实现。
 */
@Service
@RequiredArgsConstructor
public class ArticleCommentServiceImpl implements IArticleCommentService {

    private static final int MAX_CONTENT_LENGTH = 1000;
    private static final int MAX_PAGE_SIZE = 50;

    private final ArticleCommentMapper articleCommentMapper;

    private final SensitiveAiCheckService sensitiveAiCheckService;

    @Override
    public PageVO<ArticleCommentVO> listComments(Long articleId, Integer pageNo, Integer pageSize) {
        requireArticleId(articleId);
        requirePublishedArticle(articleId);

        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;

        List<ArticleCommentVO> items = articleCommentMapper.selectPage(
                articleId,
                offset,
                safePageSize
        );
        Long total = articleCommentMapper.selectCount(articleId);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<LatestCommentVO> listLatestComments(Integer pageNo, Integer pageSize, String keyword, String sort) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanKeyword = normalizeKeyword(keyword);
        String safeSort = normalizeLatestSort(sort);

        List<LatestCommentVO> items = articleCommentMapper.selectLatestPage(cleanKeyword, safeSort, offset, safePageSize);
        Long total = articleCommentMapper.selectLatestCount(cleanKeyword);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    @Transactional
    public Long createComment(Long articleId, Long userId, CommentCreateRequest request) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);
        String content = normalizeContent(request);
        ensureCommentContentSafe(content);

        Comment comment = new Comment();
        comment.setArticleId(articleId);
        comment.setUserId(userId);
        comment.setParentId(null);
        comment.setContent(content);
        comment.setStatus(0);
        comment.setLikeCount(0);

        articleCommentMapper.insert(comment);
        return comment.getId();
    }

    private String normalizeContent(CommentCreateRequest request) {
        if (request == null || request.getContent() == null || request.getContent().isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能为空");
        }

        String content = request.getContent().trim();
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能超过 1000 字");
        }

        return content;
    }

    private void ensureCommentContentSafe(String content) {
        var issues = sensitiveAiCheckService.check(content);
        if (!issues.isEmpty()) {
            throw new BusinessException(
                ResultCode.BAD_REQUEST,
                "评论命中审核规则，相关内容：" + issues.get(0).getText() + "，请修改后再提交"
            );
        }
    }

    private void requireArticleId(Long articleId) {
        if (articleId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
        }
    }

    private void requireUserId(Long userId) {
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不能为空");
        }
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeLatestSort(String sort) {
        if ("likes".equalsIgnoreCase(sort)) {
            return "likes";
        }
        return "latest";
    }

    private void requirePublishedArticle(Long articleId) {
        if (articleCommentMapper.countPublishedArticle(articleId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "已发布稿件不存在");
        }
    }
}
