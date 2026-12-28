package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.InteractionMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IInteractionService;
import cn.edu.hebtu.publicity.service.INotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 稿件互动服务实现。
 */
@Service
@RequiredArgsConstructor
public class InteractionServiceImpl implements IInteractionService {

    private final InteractionMapper interactionMapper;
    private final INotificationService notificationService;
    private final ArticleMapper articleMapper;
    private final UserMapper userMapper;

    @Override
    @Transactional
    public void likeArticle(Long articleId, Long userId) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);

        if (interactionMapper.countLike(articleId, userId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "不能重复点赞");
        }

        interactionMapper.insertLike(articleId, userId);
        interactionMapper.increaseLikeCount(articleId);

        Article article = articleMapper.selectById(articleId);
        if (article != null && !article.getAuthorId().equals(userId)) {
            String likerName = resolveUserName(userId);
            notificationService.createNotification(
                    article.getAuthorId(),
                    "收到新的赞",
                    likerName + " 赞了你的稿件《" + article.getTitle() + "》",
                    "article_like",
                    articleId
            );
        }
    }

    @Override
    @Transactional
    public void unlikeArticle(Long articleId, Long userId) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);

        int deletedRows = interactionMapper.deleteLike(articleId, userId);
        if (deletedRows > 0) {
            interactionMapper.decreaseLikeCount(articleId);
        }
    }

    @Override
    @Transactional
    public void favoriteArticle(Long articleId, Long userId) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);

        if (interactionMapper.countFavorite(articleId, userId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "不能重复收藏");
        }

        interactionMapper.insertFavorite(articleId, userId);
        interactionMapper.increaseFavoriteCount(articleId);
    }

    @Override
    @Transactional
    public void unfavoriteArticle(Long articleId, Long userId) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);

        int deletedRows = interactionMapper.deleteFavorite(articleId, userId);
        if (deletedRows > 0) {
            interactionMapper.decreaseFavoriteCount(articleId);
        }
    }

    @Override
    @Transactional
    public void shareArticle(Long articleId, Long userId) {
        requireArticleId(articleId);
        requireUserId(userId);
        requirePublishedArticle(articleId);

        interactionMapper.increaseShareCount(articleId);
    }

    @Override
    @Transactional
    public void recordView(Long articleId,
                           Long userId,
                           String clientType,
                           String ipAddress,
                           String userAgent) {
        requireArticleId(articleId);
        requirePublishedArticle(articleId);

        interactionMapper.insertViewLog(articleId, userId, clientType, ipAddress, userAgent);
        interactionMapper.increaseViewCount(articleId);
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

    private void requirePublishedArticle(Long articleId) {
        if (interactionMapper.countPublishedArticle(articleId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "已发布稿件不存在");
        }
    }

    private String resolveUserName(Long userId) {
        if (userId == null) return "未知用户";
        var user = userMapper.selectById(userId);
        if (user == null) return "未知用户";
        if (user.getNickname() != null && !user.getNickname().isBlank()) return user.getNickname();
        if (user.getUsername() != null && !user.getUsername().isBlank()) return user.getUsername();
        return "用户" + userId;
    }
}
