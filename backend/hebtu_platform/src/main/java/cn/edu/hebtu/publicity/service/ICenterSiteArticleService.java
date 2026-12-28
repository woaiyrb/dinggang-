package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.CenterSiteArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

/**
 * 中心网站文章展示服务。
 */
public interface ICenterSiteArticleService {

    PageVO<CenterSiteArticleVO> listPublished(Long sectionId, String keyword, Integer pageNo, Integer pageSize);

    CenterSiteArticleVO getPublished(Long id);

    CenterSiteArticleVO getPublishedBySectionAndArticle(Long sectionId, Long articleId);
}
