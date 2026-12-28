package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.CommentAuditRequest;
import cn.edu.hebtu.publicity.entity.pojo.Comment;
import cn.edu.hebtu.publicity.entity.pojo.CommentAuditRecord;
import cn.edu.hebtu.publicity.entity.vo.CommentVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.CommentAuditRecordMapper;
import cn.edu.hebtu.publicity.mapper.CommentMapper;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ICommentAuditService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 后台评论审核服务实现。
 */
@Service
@RequiredArgsConstructor
public class CommentAuditServiceImpl implements ICommentAuditService {

    private final CommentMapper commentMapper;

    private final CommentAuditRecordMapper commentAuditRecordMapper;

    private final cn.edu.hebtu.publicity.service.INotificationService notificationService;

    /**
     * 分页查询评论审核列表。
     */
    @Override
    public PageVO<CommentVO> listComments(Integer pageNo,
                                          Integer pageSize,
                                          Integer status,
                                          Long articleId,
                                          Long userId,
                                          String keyword) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int offset = (safePageNo - 1) * safePageSize;

        List<CommentVO> items = commentMapper.selectPage(
                status,
                articleId,
                userId,
                keyword,
                offset,
                safePageSize
        );

        Long total = commentMapper.selectCount(
                status,
                articleId,
                userId,
                keyword
        );

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    /**
     * 审核评论。
     */
    @Override
    @Transactional
    public void auditComment(Long commentId, Long auditorId, CommentAuditRequest request) {
        if (commentId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论 ID 不能为空");
        }

        if (auditorId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "审核人不能为空");
        }

        if (request == null || request.getStatus() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核状态不能为空");
        }

        if (request.getStatus() != 1 && request.getStatus() != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核状态只能是 1 或 2");
        }

        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }

        int updatedRows = commentMapper.updateStatus(commentId, request.getStatus());
        if (updatedRows == 0) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "评论状态更新失败");
        }

        CommentAuditRecord record = new CommentAuditRecord();
        record.setCommentId(commentId);
        record.setAuditorId(auditorId);
        record.setFromStatus(comment.getStatus());
        record.setToStatus(request.getStatus());
        record.setAuditComment(request.getAuditComment());

        commentAuditRecordMapper.insert(record);

        updateArticleCommentCount(comment, request.getStatus());
        sendCommentAuditNotification(comment, request.getStatus());
    }

    private void updateArticleCommentCount(Comment comment, Integer toStatus) {
        Integer fromStatus = comment.getStatus();
        if (fromStatus != 1 && toStatus == 1) {
            commentMapper.increaseArticleCommentCount(comment.getArticleId());
        }
        if (fromStatus == 1 && toStatus != 1) {
            commentMapper.decreaseArticleCommentCount(comment.getArticleId());
        }
    }

    private void sendCommentAuditNotification(Comment comment, Integer toStatus) {
        String title = toStatus == 1 ? "评论审核通过" : "评论审核未通过";
        String content = toStatus == 1
                ? "你的评论已通过审核并展示。"
                : "你的评论未通过审核，请修改后重新提交。";

        notificationService.createNotification(
                comment.getUserId(),
                title,
                content,
                "COMMENT_AUDIT",
                comment.getId()
        );
    }

    @Override
    @Transactional
    public void deleteComment(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }
        commentMapper.deleteById(commentId);
        if (comment.getStatus() == 1) {
            commentMapper.decreaseArticleCommentCount(comment.getArticleId());
        }
    }

    @Override
    @Transactional
    public void updateComment(Long commentId, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能为空");
        }
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }
        commentMapper.updateContent(commentId, content);
    }
}
