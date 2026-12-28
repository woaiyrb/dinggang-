package cn.edu.hebtu.publicity.service;

/**
 * 稿件互动服务接口。
 */
public interface IInteractionService {

    /**
     * 点赞稿件。
     */
    void likeArticle(Long articleId, Long userId);

    /**
     * 取消点赞稿件。
     */
    void unlikeArticle(Long articleId, Long userId);

    /**
     * 收藏稿件。
     */
    void favoriteArticle(Long articleId, Long userId);

    /**
     * 取消收藏稿件。
     */
    void unfavoriteArticle(Long articleId, Long userId);

    void shareArticle(Long articleId, Long userId);

    /**
     * 记录稿件浏览。
     */
    void recordView(Long articleId, Long userId, String clientType, String ipAddress, String userAgent);
}
