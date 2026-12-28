package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.WechatOfficialProperties;
import cn.edu.hebtu.publicity.entity.dto.ArticlePublishRequest;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetVO;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.security.PublicImageDownloader;
import cn.edu.hebtu.publicity.service.WechatOfficialAccountService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.File;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Generated;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.WxMpMassTagMessage;
import me.chanjar.weixin.mp.bean.draft.WxMpAddDraft;
import me.chanjar.weixin.mp.bean.draft.WxMpDraftArticles;
import me.chanjar.weixin.mp.bean.material.WxMediaImgUploadResult;
import me.chanjar.weixin.mp.bean.material.WxMpMaterial;
import me.chanjar.weixin.mp.bean.material.WxMpMaterialUploadResult;
import me.chanjar.weixin.mp.bean.result.WxMpMassSendResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class WechatOfficialAccountServiceImpl implements WechatOfficialAccountService {
   @Generated
   private static final Logger log = LoggerFactory.getLogger(WechatOfficialAccountServiceImpl.class);
   private static final String DEFAULT_AUTHOR = "HEBTU";
   private static final Pattern IMG_SRC_PATTERN = Pattern.compile("(<img\\b[^>]*?\\bsrc=[\"'])([^\"']+)([\"'][^>]*>)", 2);
   private final WechatOfficialProperties properties;
   private final WxMpService wxMpService;
   private final ObjectMapper objectMapper;
   private final PublicImageDownloader imageDownloader;

   public WechatOfficialAccountService.PublishResult publishArticle(AuditArticleVO article, List<ArticleAssetVO> assets, ArticlePublishRequest request) {
      this.validateConfig();
      this.validateArticle(article);
      String thumbMediaId = this.resolveThumbMediaId(article, assets);
      String content = this.uploadContentImages(StringUtils.hasText(article.getContent()) ? article.getContent() : "");
      String mediaId = this.addDraft(article, thumbMediaId, content, request);
      if (request != null) {
         Integer mode = request.getPublishMode();
         if (mode != null && mode == 1) {
            String publishId = this.submitFreePublish(mediaId);
            return new WechatOfficialAccountService.PublishResult(mediaId, publishId, true, "{\"media_id\":\"" + mediaId + "\"}", "{\"publish_id\":\"" + publishId + "\"}");
         }

         if (mode != null && mode == 2) {
            String msgId = this.massSendAll(mediaId);
            return new WechatOfficialAccountService.PublishResult(mediaId, msgId, true, "{\"media_id\":\"" + mediaId + "\"}", "{\"msg_id\":\"" + msgId + "\"}");
         }
      }

      return new WechatOfficialAccountService.PublishResult(mediaId, (String)null, false, "{\"media_id\":\"" + mediaId + "\"}", (String)null);
   }

   private void validateConfig() {
      if (!StringUtils.hasText(this.properties.getAppId()) || !StringUtils.hasText(this.properties.getAppSecret())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "WeChat Official Account AppID/AppSecret is not configured");
      }
   }

   private void validateArticle(AuditArticleVO article) {
      if (article != null && article.getId() != null) {
         if (!StringUtils.hasText(article.getTitle())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "Article title cannot be empty");
         } else if (article.getType() != null && article.getType() != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "WeChat Official Account only supports text-image articles");
         }
      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Article cannot be empty");
      }
   }

   private String resolveThumbMediaId(AuditArticleVO article, List<ArticleAssetVO> assets) {
      String coverUrl = this.firstText(article.getCoverUrl(), this.firstImageAssetUrl(assets));
      if (StringUtils.hasText(coverUrl)) {
         try {
            label74: {
               File coverFile = this.downloadToFile(coverUrl);

               String var7;
               try {
                  WxMpMaterial material = new WxMpMaterial();
                  material.setFile(coverFile);
                  material.setName(coverFile.getName());
                  WxMpMaterialUploadResult result = this.wxMpService.getMaterialService().materialFileUpload("image", material);
                  if (!StringUtils.hasText(result.getMediaId())) {
                     break label74;
                  }

                  var7 = result.getMediaId();
               } finally {
                  coverFile.delete();
               }

               return var7;
            }
         } catch (Exception var12) {
            log.warn("Upload WeChat cover material failed");
            if (!StringUtils.hasText(this.properties.getDefaultThumbMediaId())) {
               throw new BusinessException(ResultCode.INTERNAL_ERROR, "Upload WeChat cover material failed");
            }
         }
      }

      if (StringUtils.hasText(this.properties.getDefaultThumbMediaId())) {
         return this.properties.getDefaultThumbMediaId().trim();
      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Publishing to WeChat requires a cover image or WECHAT_OFFICIAL_DEFAULT_THUMB_MEDIA_ID");
      }
   }

   private String uploadContentImages(String html) {
      if (!StringUtils.hasText(html)) {
         return "";
      } else {
         Matcher matcher = IMG_SRC_PATTERN.matcher(html);

         StringBuffer result;
         String replacementSrc;
         for(result = new StringBuffer(); matcher.find(); matcher.appendReplacement(result, Matcher.quoteReplacement(matcher.group(1) + replacementSrc + matcher.group(3)))) {
            String src = matcher.group(2);
            replacementSrc = src;
            if (StringUtils.hasText(src) && !this.isWechatHostedImage(src)) {
               try {
                  File imageFile = this.downloadToFile(src);

                  try {
                     WxMediaImgUploadResult uploadResult = this.wxMpService.getMaterialService().mediaImgUpload(imageFile);
                     if (StringUtils.hasText(uploadResult.getUrl())) {
                        replacementSrc = uploadResult.getUrl();
                     }
                  } finally {
                     imageFile.delete();
                  }
               } catch (Exception var12) {
                  log.warn("Upload WeChat content image failed; original source retained");
               }
            }
         }

         matcher.appendTail(result);
         return result.toString();
      }
   }

   private String addDraft(AuditArticleVO article, String thumbMediaId, String content, ArticlePublishRequest request) {
      try {
         WxMpDraftArticles draftArticle = new WxMpDraftArticles();
         draftArticle.setTitle(this.truncate(article.getTitle(), 64));
         draftArticle.setAuthor(this.truncate(this.firstText(article.getAuthorName(), "HEBTU"), 8));
         draftArticle.setDigest(this.truncate(this.firstText(article.getSummary(), this.stripHtml(content)), 120));
         draftArticle.setContent(content);
         draftArticle.setThumbMediaId(thumbMediaId);
         draftArticle.setNeedOpenComment(request != null && request.isWechatNeedOpenComment() ? 1 : 0);
         draftArticle.setOnlyFansCanComment(request != null && request.isWechatOnlyFansCanComment() ? 1 : 0);
         WxMpAddDraft draft = new WxMpAddDraft();
         draft.setArticles(new ArrayList());
         draft.getArticles().add(draftArticle);
         return this.wxMpService.getDraftService().addDraft(draft);
      } catch (WxErrorException e) {
         log.error("Create WeChat draft failed", e);
         throw new BusinessException(ResultCode.INTERNAL_ERROR, "Create WeChat draft failed: " + e.getError().getErrorMsg());
      }
   }

   private String submitFreePublish(String mediaId) {
      try {
         return this.wxMpService.getFreePublishService().submit(mediaId);
      } catch (WxErrorException e) {
         log.error("Submit WeChat publish failed", e);
         throw new BusinessException(ResultCode.INTERNAL_ERROR, "Submit WeChat publish failed: " + e.getError().getErrorMsg());
      }
   }

   private String massSendAll(String mediaId) {
      try {
         WxMpMassTagMessage massMessage = new WxMpMassTagMessage();
         massMessage.setMsgType("mpnews");
         massMessage.setMediaId(mediaId);
         massMessage.setSendAll(true);
         massMessage.setSendIgnoreReprint(false);
         WxMpMassSendResult result = this.wxMpService.getMassMessageService().massGroupMessageSend(massMessage);
         return result.getMsgId();
      } catch (WxErrorException e) {
         log.error("Submit WeChat mass send failed", e);
         throw new BusinessException(ResultCode.INTERNAL_ERROR, "Submit WeChat mass send failed: " + e.getError().getErrorMsg());
      }
   }

   private File downloadToFile(String url) {
      return this.imageDownloader.download(url);
   }

   private boolean isWechatHostedImage(String source) {
      try {
         URI uri = URI.create(source);
         return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme())) && "mmbiz.qpic.cn".equalsIgnoreCase(uri.getHost()) && uri.getRawUserInfo() == null;
      } catch (IllegalArgumentException var3) {
         return false;
      }
   }

   private String firstImageAssetUrl(List<ArticleAssetVO> assets) {
      return assets == null ? null : (String)assets.stream().filter((asset) -> asset != null && asset.getAssetType() != null && asset.getAssetType() == 1).map(ArticleAssetVO::getUrl).filter(StringUtils::hasText).findFirst().orElse(null);
   }

   private String firstText(String first, String fallback) {
      return StringUtils.hasText(first) ? first.trim() : fallback;
   }

   private String stripHtml(String html) {
      return !StringUtils.hasText(html) ? "" : html.replaceAll("<[^>]+>", "").replace("&nbsp;", " ").replace("&amp;", "&").trim();
   }

   private String truncate(String text, int maxLength) {
      if (!StringUtils.hasText(text)) {
         return "";
      } else {
         String trimmed = text.trim();
         return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
      }
   }

   @Generated
   public WechatOfficialAccountServiceImpl(final WechatOfficialProperties properties, final WxMpService wxMpService, final ObjectMapper objectMapper, final PublicImageDownloader imageDownloader) {
      this.properties = properties;
      this.wxMpService = wxMpService;
      this.objectMapper = objectMapper;
      this.imageDownloader = imageDownloader;
   }
}
