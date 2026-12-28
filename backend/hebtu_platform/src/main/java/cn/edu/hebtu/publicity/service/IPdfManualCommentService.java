package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualCommentVO;

public interface IPdfManualCommentService {

    PageVO<PdfManualCommentVO> listComments(Long manualId, Integer pageNo, Integer pageSize);

    Long createComment(Long manualId, Long userId, CommentCreateRequest request);
}

