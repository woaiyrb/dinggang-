package cn.edu.hebtu.publicity.controller.portal;

import cn.edu.hebtu.publicity.entity.vo.CenterSiteArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ICenterSiteArticleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 中心网站文章公开展示接口。
 */
@RestController
@RequestMapping("/portal/center-site")
@RequiredArgsConstructor
public class CenterSiteArticleController {

    private final ICenterSiteArticleService centerSiteArticleService;

    @GetMapping("/articles")
    public Result<PageVO<CenterSiteArticleVO>> listArticles(
            @RequestParam(name = "section_id", required = false) Long sectionId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        return Result.success(centerSiteArticleService.listPublished(sectionId, keyword, pageNo, pageSize));
    }

    @GetMapping("/articles/{id}")
    public Result<CenterSiteArticleVO> getArticle(@PathVariable("id") Long id) {
        return Result.success(centerSiteArticleService.getPublished(id));
    }

    @GetMapping("/sections/{section_id}/articles")
    public Result<PageVO<CenterSiteArticleVO>> listSectionArticles(
            @PathVariable("section_id") Long sectionId,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        return Result.success(centerSiteArticleService.listPublished(sectionId, keyword, pageNo, pageSize));
    }

    @GetMapping("/sections/{section_id}/articles/{article_id}")
    public Result<CenterSiteArticleVO> getSectionArticle(
            @PathVariable("section_id") Long sectionId,
            @PathVariable("article_id") Long articleId) {
        return Result.success(centerSiteArticleService.getPublishedBySectionAndArticle(sectionId, articleId));
    }
}
