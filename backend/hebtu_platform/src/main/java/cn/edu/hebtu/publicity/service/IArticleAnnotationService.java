package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.ArticleAnnotationCreateRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleAnnotationVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

public interface IArticleAnnotationService {

    PageVO<ArticleAnnotationVO> listAnnotations(Long articleId, Integer pageNo, Integer pageSize);

    Long createAnnotation(Long articleId, Long userId, ArticleAnnotationCreateRequest request);

    void deleteAnnotation(Long articleId, Long annotationId, Long userId, boolean allowManageAll);
}
