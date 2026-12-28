package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.ArticleSaveRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetUploadVO;
import cn.edu.hebtu.publicity.entity.vo.ArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import org.springframework.web.multipart.MultipartFile;

public interface ArticleService {

    Long saveArticle(ArticleSaveRequest request);

    void updateArticle(Long articleId, ArticleSaveRequest request);

    void submitArticle(Long articleId);

    void withdrawArticle(Long articleId);

    ArticleVO getMineArticle(Long articleId);

    ArticleVO getVisibleOrMineArticle(Long articleId, Long currentUserId);

    PageVO<ArticleVO> listMineArticles(Integer pageNo, Integer pageSize, Integer status, String keyword, Long categoryId, String startDate, String endDate);

    PageVO<ArticleVO> listDrafts(Integer pageNo, Integer pageSize);

    void deleteDraft(Long articleId);

    void deleteMineArticle(Long articleId);

    void pinMineArticle(Long articleId, Boolean pinned);

    ArticleAssetUploadVO uploadImage(MultipartFile file);

    ArticleAssetUploadVO uploadCover(MultipartFile file);
}
