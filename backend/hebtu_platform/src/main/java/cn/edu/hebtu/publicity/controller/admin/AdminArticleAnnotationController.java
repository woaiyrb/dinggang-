package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ArticleAnnotationCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleAnnotationVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IArticleAnnotationService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/articles")
@RequiredArgsConstructor
@Validated
public class AdminArticleAnnotationController {

    private final IArticleAnnotationService articleAnnotationService;

    @GetMapping("/{article_id}/annotations")
    public Result<PageVO<ArticleAnnotationVO>> listAnnotations(
            @PathVariable("article_id") Long articleId,
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize) {
        return Result.success(articleAnnotationService.listAnnotations(articleId, pageNo, pageSize));
    }

    @PostMapping("/{article_id}/annotations")
    public Result<IdResponseVO> createAnnotation(@PathVariable("article_id") Long articleId,
                                                 @RequestBody ArticleAnnotationCreateRequest request) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        Long annotationId = articleAnnotationService.createAnnotation(articleId, userId, request);
        return Result.success(new IdResponseVO(annotationId));
    }

    @DeleteMapping("/{article_id}/annotations/{annotation_id}")
    public Result<Void> deleteAnnotation(@PathVariable("article_id") Long articleId,
                                         @PathVariable("annotation_id") Long annotationId) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        articleAnnotationService.deleteAnnotation(articleId, annotationId, userId, true);
        return Result.success();
    }

    @PostMapping("/{article_id}/annotations/{annotation_id}/delete")
    public Result<Void> deleteAnnotationViaPost(@PathVariable("article_id") Long articleId,
                                         @PathVariable("annotation_id") Long annotationId) {
        return deleteAnnotation(articleId, annotationId);
    }
}
