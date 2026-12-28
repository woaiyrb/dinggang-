package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.AuditProcessRequest;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

/**
 * 稿件审核服务接口。
 */
public interface IArticleAuditService {

    /**
     * 分页查询待审核稿件。
     */
    PageVO<AuditArticleVO> listTodos(Integer pageNo, Integer pageSize, Integer status, Long teamId, Long categoryId);

    /**
     * 分页查询审核记录。
     */
    PageVO<AuditRecordVO> listRecords(Integer pageNo, Integer pageSize, Long articleId);

    /**
     * 处理稿件审核。
     */
    void processAudit(AuditProcessRequest request);
}
