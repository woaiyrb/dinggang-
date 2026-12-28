package cn.edu.hebtu.publicity.service;

public interface ArticleAiReviewService {

    void reviewArticleAsync(Long articleId);

    void recoverInterruptedReviews();
}
