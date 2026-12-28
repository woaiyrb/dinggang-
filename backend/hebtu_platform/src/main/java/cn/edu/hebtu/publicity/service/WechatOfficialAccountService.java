package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.ArticlePublishRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetVO;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import java.util.List;

/**
 * Publishes approved articles to a WeChat Official Account.
 */
public interface WechatOfficialAccountService {

    PublishResult publishArticle(AuditArticleVO article, List<ArticleAssetVO> assets, ArticlePublishRequest request);

    record PublishResult(
        String mediaId,
        String publishId,
        boolean submitted,
        String draftResponse,
        String publishResponse
    ) {
    }
}
