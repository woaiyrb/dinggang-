package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.ArticlePublishRequest;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import java.time.LocalDate;

/**
 * 后台稿件管理与发布服务接口。
 */
public interface IArticlePublishService {

    /**
     * 分页查询管理端稿件列表。
     */
    PageVO<AuditArticleVO> listArticles(Integer pageNo,
                                        Integer pageSize,
                                        Integer status,
                                        Long teamId,
                                        Long categoryId,
                                        String keyword,
                                        LocalDate startDate,
                                        LocalDate endDate);

    /**
     * 查询管理端稿件详情。
     */
    AuditArticleVO getArticleDetail(Long articleId);

    /**
     * 发布稿件。
     */
    void publishArticle(Long articleId, Long publisherId, ArticlePublishRequest request);

    /**
     * 管理员删除稿件（包含已发布稿件）。
     */
    void deleteArticle(Long articleId, Long operatorId);
}
