package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.CommentAuditRequest;
import cn.edu.hebtu.publicity.entity.vo.CommentVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

/**
 * 后台评论审核服务接口。
 */
public interface ICommentAuditService {

    /**
     * 分页查询评论审核列表。
     */
    PageVO<CommentVO> listComments(Integer pageNo,
                                   Integer pageSize,
                                   Integer status,
                                   Long articleId,
                                   Long userId,
                                   String keyword);

    /**
     * 审核评论。
     */
    void auditComment(Long commentId, Long auditorId, CommentAuditRequest request);

    /**
     * 删除评论。
     */
    void deleteComment(Long commentId);

    /**
     * 更新评论。
     */
    void updateComment(Long commentId, String content);
}
