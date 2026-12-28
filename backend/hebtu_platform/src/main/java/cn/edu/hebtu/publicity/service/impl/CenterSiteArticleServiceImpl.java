package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.CenterSiteArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.CenterSiteArticleMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ICenterSiteArticleService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 中心网站文章展示服务实现。
 */
@Service
@RequiredArgsConstructor
public class CenterSiteArticleServiceImpl implements ICenterSiteArticleService {

    private final CenterSiteArticleMapper centerSiteArticleMapper;

    @Override
    public PageVO<CenterSiteArticleVO> listPublished(Long sectionId, String keyword, Integer pageNo, Integer pageSize) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int offset = (safePageNo - 1) * safePageSize;
        String normalizedKeyword = normalizeKeyword(keyword);

        List<CenterSiteArticleVO> items = centerSiteArticleMapper.selectPage(
                sectionId,
                normalizedKeyword,
                offset,
                safePageSize
        );
        Long total = centerSiteArticleMapper.selectCount(sectionId, normalizedKeyword);
        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public CenterSiteArticleVO getPublished(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "中心网站文章 ID 不能为空");
        }
        CenterSiteArticleVO article = centerSiteArticleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "中心网站文章不存在");
        }
        return article;
    }

    @Override
    public CenterSiteArticleVO getPublishedBySectionAndArticle(Long sectionId, Long articleId) {
        if (sectionId == null || articleId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "栏目 ID 和稿件 ID 不能为空");
        }
        CenterSiteArticleVO article = centerSiteArticleMapper.selectBySectionAndArticle(sectionId, articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "中心网站文章不存在");
        }
        return article;
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim();
    }
}
