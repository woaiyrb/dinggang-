package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleCommentVO;
import cn.edu.hebtu.publicity.entity.vo.LatestCommentVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

/**
 * 前台稿件评论服务接口。
 */
public interface IArticleCommentService {

    /**
     * 查询稿件评论列表。
     */
    PageVO<ArticleCommentVO> listComments(Long articleId, Integer pageNo, Integer pageSize);

    /**
     * 查询全站最新评论列表。
     */
    PageVO<LatestCommentVO> listLatestComments(Integer pageNo, Integer pageSize, String keyword, String sort);

    /**
     * 发表评论。
     */
    Long createComment(Long articleId, Long userId, CommentCreateRequest request);
}
