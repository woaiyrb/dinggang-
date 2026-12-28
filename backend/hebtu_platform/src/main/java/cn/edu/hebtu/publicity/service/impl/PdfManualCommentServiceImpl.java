package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.pojo.PdfManualComment;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualCommentVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.PdfManualCommentMapper;
import cn.edu.hebtu.publicity.mapper.PdfManualMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IPdfManualCommentService;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PdfManualCommentServiceImpl implements IPdfManualCommentService {

    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_CONTENT_LENGTH = 1000;

    private final PdfManualCommentMapper pdfManualCommentMapper;
    private final PdfManualMapper pdfManualMapper;
    private final SensitiveAiCheckService sensitiveAiCheckService;

    @Override
    public PageVO<PdfManualCommentVO> listComments(Long manualId, Integer pageNo, Integer pageSize) {
        requirePublishedManual(manualId);
        int safePageNo = normalizePageNo(pageNo);
        int safePageSize = normalizePageSize(pageSize);
        int offset = (safePageNo - 1) * safePageSize;
        return new PageVO<>(
            pdfManualCommentMapper.selectPage(manualId, offset, safePageSize),
            safePageNo,
            safePageSize,
            pdfManualCommentMapper.countPage(manualId)
        );
    }

    @Override
    @Transactional
    public Long createComment(Long manualId, Long userId, CommentCreateRequest request) {
        requirePublishedManual(manualId);
        requireUserId(userId);
        String content = normalizeContent(request);
        ensureContentSafe(content);

        PdfManualComment comment = new PdfManualComment();
        comment.setManualId(manualId);
        comment.setUserId(userId);
        comment.setContent(content);
        comment.setStatus(1);
        comment.setLikeCount(0);
        pdfManualCommentMapper.insert(comment);
        pdfManualMapper.increaseCommentCount(manualId);
        return comment.getId();
    }

    private void requirePublishedManual(Long manualId) {
        if (manualId == null || manualId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "展示册 ID 不能为空");
        }
        if (pdfManualMapper.countPublishedManual(manualId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "展示册不存在或未展示");
        }
    }

    private void requireUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不能为空");
        }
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

    private void ensureContentSafe(String content) {
        var issues = sensitiveAiCheckService.check(content);
        if (!issues.isEmpty()) {
            throw new BusinessException(
                ResultCode.BAD_REQUEST,
                "评论命中审核规则，相关内容：" + issues.get(0).getText() + "，请修改后再提交"
            );
        }
    }

    private int normalizePageNo(Integer pageNo) {
        return pageNo == null || pageNo < 1 ? 1 : pageNo;
    }

    private int normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}

