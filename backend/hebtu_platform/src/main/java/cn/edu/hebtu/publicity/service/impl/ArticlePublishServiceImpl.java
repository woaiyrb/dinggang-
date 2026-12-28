package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.client.OfficialSiteClient;
import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.dto.ArticlePublishRequest;
import cn.edu.hebtu.publicity.entity.dto.official.OfficialSiteArticleSaveDTO;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetVO;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.CenterSiteArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.official.OfficialSiteArticleVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.ArticlePublishMapper;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.CenterSiteArticleMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.security.RichTextSafety;
import cn.edu.hebtu.publicity.service.IArticlePublishService;
import cn.edu.hebtu.publicity.service.INotificationService;
import cn.edu.hebtu.publicity.service.PermissionService;
import cn.edu.hebtu.publicity.service.WechatOfficialAccountService;
import cn.edu.hebtu.publicity.utils.WechatMpUtils;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class ArticlePublishServiceImpl implements IArticlePublishService {
   private static final int APPROVED_STATUS = 6;
   private static final String LEGACY_SYSTEM_ADMIN_ROLE = "SYSTEM_ADMIN";
   private static final String LEGACY_INSTRUCTOR_ROLE = "INSTRUCTOR";
   private static final String WECHAT_CHANNEL = "wechat";
   private static final String CENTER_SITE_CHANNEL = "center_site";
   private static final String OFFICIAL_SITE_CHANNEL = "official_site";
   private final ArticlePublishMapper articlePublishMapper;
   private final ArticleMapper articleMapper;
   private final CenterSiteArticleMapper centerSiteArticleMapper;
   private final INotificationService notificationService;
   private final WechatOfficialAccountService wechatOfficialAccountService;
   private final WechatMpUtils wechatMpUtils;
   private final AuthProperties authProperties;
   private final JsonMapper jsonMapper;
   private final AuditPermissionMapper auditPermissionMapper;
   private final PermissionService permissionService;
   private final OfficialSiteClient officialSiteClient;
   private final AuthMapper authMapper;

   public PageVO<AuditArticleVO> listArticles(Integer pageNo, Integer pageSize, Integer status, Long teamId, Long categoryId, String keyword, LocalDate startDate, LocalDate endDate) {
      if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "开始日期不能晚于结束日期");
      } else {
         LocalDateTime startAt = startDate == null ? null : startDate.atStartOfDay();
         LocalDateTime endBefore = endDate == null ? null : endDate.plusDays(1L).atStartOfDay();
         int safePageNo = pageNo != null && pageNo >= 1 ? pageNo : 1;
         int safePageSize = pageSize != null && pageSize >= 1 ? pageSize : 10;
         int offset = (safePageNo - 1) * safePageSize;
         Long scopedTeamId = this.resolveListTeamId(teamId);
         String normalizedKeyword = this.normalizeKeyword(keyword);
         List<AuditArticleVO> items = this.articlePublishMapper.selectArticles(status, scopedTeamId, categoryId, normalizedKeyword, startAt, endBefore, offset, safePageSize);
         Long total = this.articlePublishMapper.selectArticleCount(status, scopedTeamId, categoryId, normalizedKeyword, startAt, endBefore);
         return new PageVO<AuditArticleVO>(items, safePageNo, safePageSize, total);
      }
   }

   public AuditArticleVO getArticleDetail(Long articleId) {
      if (articleId == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
      } else {
         AuditArticleVO article = this.articlePublishMapper.selectArticleDetail(articleId);
         if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
         } else {
            this.checkArticleReadable(article);
            if (Integer.valueOf(7).equals(article.getStatus()) && !StringUtils.hasText(article.getExternalUrl())) {
               String publishId = this.articlePublishMapper.selectWechatPublishId(articleId);
               if (StringUtils.hasText(publishId)) {
                  String fetchedUrl = this.wechatMpUtils.getArticleUrlNow(publishId);
                  if (StringUtils.hasText(fetchedUrl)) {
                     article.setExternalUrl(fetchedUrl);
                     this.articlePublishMapper.publishArticle(articleId, fetchedUrl);
                  }
               }
            }

            return article;
         }
      }
   }

   @Transactional
   public void publishArticle(Long articleId, Long publisherId, ArticlePublishRequest request) {
      this.permissionService.requireAdmin();
      if (articleId == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
      } else if (publisherId == null) {
         throw new BusinessException(ResultCode.UNAUTHORIZED, "发布人不能为空");
      } else if (request != null && request.getChannels() != null && !request.getChannels().isEmpty()) {
         if (this.hasChannel(request, "center_site") && request.getCenterSectionId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "中心官网栏目 ID 不能为空");
         } else {
            Integer status = this.articlePublishMapper.selectArticleStatus(articleId);
            if (status == null) {
               throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
            } else if (status != 6) {
               throw new BusinessException(ResultCode.CONFLICT, "只有审核通过的稿件才能发布");
            } else {
               String externalUrl = this.normalizeKeyword(request.getExternalUrl());
               if (!RichTextSafety.isSafeNavigationUrl(externalUrl)) {
                  throw new BusinessException(ResultCode.BAD_REQUEST, "原文链接不能使用可执行内容或本地文件协议");
               } else {
                  AuditArticleVO article = this.articlePublishMapper.selectArticleDetail(articleId);
                  List<ArticleAssetVO> assets = this.articleMapper.selectAssets(articleId);
                  String requestPayload = this.toJson(request);

                  for(String channel : request.getChannels()) {
                     if ("wechat".equalsIgnoreCase(channel)) {
                        WechatOfficialAccountService.PublishResult result = this.wechatOfficialAccountService.publishArticle(article, assets, request);
                        if (request.getPublishMode() != null && request.getPublishMode() == 1 && result.publishId() != null) {
                           String fetchedUrl = this.wechatMpUtils.getArticleUrlWithPolling(result.publishId());
                           if (fetchedUrl != null && externalUrl == null) {
                              externalUrl = fetchedUrl;
                           }
                        }

                        String syncTaskExternalId = null;
                        if (request.getPublishMode() != null && (request.getPublishMode() == 1 || request.getPublishMode() == 2)) {
                           syncTaskExternalId = result.publishId();
                        }

                        this.articlePublishMapper.insertCompletedSyncTask(articleId, channel, publisherId, requestPayload, this.toJson(result), syncTaskExternalId);
                     } else if ("center_site".equalsIgnoreCase(channel)) {
                        CenterSiteArticleVO published = this.publishToCenterSite(article, publisherId, request);
                        this.articlePublishMapper.insertCompletedSyncTask(articleId, channel, publisherId, requestPayload, this.toJson(published), String.valueOf(published.getId()));
                     } else if ("official_site".equalsIgnoreCase(channel)) {
                        OfficialSiteArticleVO published = this.publishToOfficialSite(article, request);
                        this.articlePublishMapper.insertCompletedSyncTask(articleId, channel, publisherId, requestPayload, this.toJson(published), published.getArticleId() == null ? null : String.valueOf(published.getArticleId()));
                     } else {
                        this.articlePublishMapper.insertSyncTask(articleId, channel, publisherId, requestPayload);
                     }
                  }

                  int updatedRows = this.articlePublishMapper.publishArticle(articleId, externalUrl);
                  if (updatedRows == 0) {
                     throw new BusinessException(ResultCode.INTERNAL_ERROR, "稿件发布失败");
                  } else {
                     this.sendPublishNotification(articleId);
                  }
               }
            }
         }
      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "发布渠道不能为空");
      }
   }

   private boolean hasChannel(ArticlePublishRequest request, String expectedChannel) {
      return request != null && request.getChannels() != null && request.getChannels().stream().anyMatch((channel) -> expectedChannel.equalsIgnoreCase(channel));
   }

   private CenterSiteArticleVO publishToCenterSite(AuditArticleVO article, Long publisherId, ArticlePublishRequest request) {
      Long sectionId = request.getCenterSectionId();
      String publishUrl = "/portal/center-site/sections/" + sectionId + "/articles/" + article.getId();
      this.centerSiteArticleMapper.upsertPublishedArticle(article.getId(), sectionId, article.getTitle(), article.getSummary(), article.getContent(), article.getCoverUrl(), article.getAuthorName(), article.getTeamName(), article.getCategoryName(), publishUrl, publisherId);
      CenterSiteArticleVO published = this.centerSiteArticleMapper.selectBySectionAndArticle(sectionId, article.getId());
      if (published == null) {
         throw new BusinessException(ResultCode.INTERNAL_ERROR, "中心网站发布记录生成失败");
      } else {
         return published;
      }
   }

   private OfficialSiteArticleVO publishToOfficialSite(AuditArticleVO article, ArticlePublishRequest request) {
      if (!this.officialSiteClient.isEnabled()) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "外部官网对接未启用，请检查 app.official-site 配置");
      } else {
         String categoryCode = StringUtils.hasText(request.getOfficialSiteCategoryCode()) ? request.getOfficialSiteCategoryCode() : article.getCategoryCode();
         if (!StringUtils.hasText(categoryCode)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "官网文章分类编码不能为空，请先为稿件设置投稿类别");
         } else {
            OfficialSiteArticleSaveDTO saveDTO = new OfficialSiteArticleSaveDTO();
            saveDTO.setTitle(article.getTitle());
            saveDTO.setCategoryCode(categoryCode);
            saveDTO.setCoverUrl(article.getCoverUrl());
            saveDTO.setContent(article.getContent());
            return this.officialSiteClient.publishArticle(saveDTO, "article-" + article.getId());
         }
      }
   }

   private String normalizeKeyword(String keyword) {
      return keyword != null && !keyword.isBlank() ? keyword.trim() : null;
   }

   private Long resolveListTeamId(Long requestedTeamId) {
      if (!this.authProperties.isEnabled()) {
         return requestedTeamId;
      } else {
         CurrentUser currentUser = this.requireActiveReader();
         String roleCode = currentUser.getRoleCode();
         if (this.isAdmin(roleCode)) {
            return requestedTeamId;
         } else {
            List<AuditPermission> perms = this.auditPermissionMapper.selectListByUserId(currentUser.getUserId());
            if (!perms.isEmpty()) {
               boolean hasGlobalPerm = perms.stream().anyMatch((p) -> p.getTargetTeamId() == null);
               if (hasGlobalPerm) {
                  return requestedTeamId;
               }

               List<Long> permittedTeamIds = perms.stream().map(AuditPermission::getTargetTeamId).filter(Objects::nonNull).distinct().toList();
               if (requestedTeamId == null) {
                  if (permittedTeamIds.size() == 1) {
                     return (Long)permittedTeamIds.get(0);
                  }

                  throw new BusinessException(ResultCode.FORBIDDEN, "由于您有多个分队权限，请明确指定分队ID进行查询");
               }

               if (permittedTeamIds.contains(requestedTeamId)) {
                  return requestedTeamId;
               }
            }

            if (this.isTeacher(roleCode)) {
               Long teamId = this.requireTeacherTeamId(currentUser);
               if (requestedTeamId != null && !teamId.equals(requestedTeamId)) {
                  throw new BusinessException(ResultCode.FORBIDDEN, "教师只能查看所属分队的稿件");
               } else {
                  return teamId;
               }
            } else {
               throw new BusinessException(ResultCode.FORBIDDEN, "当前账号无权查看管理端稿件");
            }
         }
      }
   }

   private void checkArticleReadable(AuditArticleVO article) {
      if (this.authProperties.isEnabled()) {
         CurrentUser currentUser = this.requireActiveReader();
         String roleCode = currentUser.getRoleCode();
         if (!this.isAdmin(roleCode)) {
            List<AuditPermission> perms = this.auditPermissionMapper.selectListByUserId(currentUser.getUserId());
            if (!perms.isEmpty()) {
               boolean hasPerm = perms.stream().anyMatch((p) -> p.getTargetTeamId() == null || p.getTargetTeamId().equals(article.getTeamId()));
               if (hasPerm) {
                  return;
               }
            }

            if (this.isTeacher(roleCode)) {
               Long teamId = this.requireTeacherTeamId(currentUser);
               if (article.getTeamId() == null || !teamId.equals(article.getTeamId())) {
                  throw new BusinessException(ResultCode.FORBIDDEN, "教师只能查看所属分队的稿件");
               }
            } else {
               throw new BusinessException(ResultCode.FORBIDDEN, "当前账号无权查看管理端稿件");
            }
         }
      }
   }

   private CurrentUser requireActiveReader() {
      CurrentUser tokenUser = UserContext.requireCurrentUser();
      AuthUserPO user = this.authMapper.selectAuthUserById(tokenUser.getUserId());
      if (user != null && Integer.valueOf(1).equals(user.getUserStatus()) && Integer.valueOf(1).equals(user.getRoleStatus())) {
         return CurrentUser.builder().userId(user.getId()).roleCode(user.getRoleCode()).teamId(user.getTeamId()).regionId(user.getRegionId()).build();
      } else {
         throw new BusinessException(ResultCode.FORBIDDEN, "账号或角色已停用，请联系管理员");
      }
   }

   private Long requireTeacherTeamId(CurrentUser currentUser) {
      Long teamId = currentUser.getTeamId();
      if (teamId == null) {
         throw new BusinessException(ResultCode.FORBIDDEN, "当前教师未绑定分队，无法查看稿件");
      } else {
         return teamId;
      }
   }

   private boolean isAdmin(String roleCode) {
      return RoleCode.isAdmin(roleCode) || "SYSTEM_ADMIN".equals(roleCode);
   }

   private boolean isTeacher(String roleCode) {
      return RoleCode.isTeacher(roleCode) || "INSTRUCTOR".equals(roleCode);
   }

   private String toJson(Object value) {
      try {
         return this.jsonMapper.writeValueAsString(value);
      } catch (JacksonException var3) {
         throw new BusinessException(ResultCode.INTERNAL_ERROR, "发布请求序列化失败");
      }
   }

   @Transactional
   public void deleteArticle(Long articleId, Long operatorId) {
      this.permissionService.requireAdmin();
      if (articleId == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
      } else if (operatorId == null) {
         throw new BusinessException(ResultCode.UNAUTHORIZED, "操作人不能为空");
      } else {
         AuditArticleVO article = this.articlePublishMapper.selectArticleDetail(articleId);
         if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
         } else {
            int deletedRows = this.articlePublishMapper.deleteArticle(articleId);
            if (deletedRows == 0) {
               throw new BusinessException(ResultCode.INTERNAL_ERROR, "稿件删除失败");
            } else {
               Long authorId = article.getAuthorId();
               if (authorId != null) {
                  this.notificationService.createNotification(authorId, "稿件已被删除", "管理员已删除你的稿件《" + article.getTitle() + "》。", "ARTICLE_DELETE", articleId);
               }

            }
         }
      }
   }

   private void sendPublishNotification(Long articleId) {
      Long authorId = this.articlePublishMapper.selectArticleAuthorId(articleId);
      if (authorId != null) {
         String articleTitle = this.articlePublishMapper.selectArticleTitle(articleId);
         this.notificationService.createNotification(authorId, "稿件发布成功", "你的稿件《" + articleTitle + "》已发布。", "ARTICLE_PUBLISH", articleId);
      }
   }

   @Generated
   public ArticlePublishServiceImpl(final ArticlePublishMapper articlePublishMapper, final ArticleMapper articleMapper, final CenterSiteArticleMapper centerSiteArticleMapper, final INotificationService notificationService, final WechatOfficialAccountService wechatOfficialAccountService, final WechatMpUtils wechatMpUtils, final AuthProperties authProperties, final JsonMapper jsonMapper, final AuditPermissionMapper auditPermissionMapper, final PermissionService permissionService, final OfficialSiteClient officialSiteClient, final AuthMapper authMapper) {
      this.articlePublishMapper = articlePublishMapper;
      this.articleMapper = articleMapper;
      this.centerSiteArticleMapper = centerSiteArticleMapper;
      this.notificationService = notificationService;
      this.wechatOfficialAccountService = wechatOfficialAccountService;
      this.wechatMpUtils = wechatMpUtils;
      this.authProperties = authProperties;
      this.jsonMapper = jsonMapper;
      this.auditPermissionMapper = auditPermissionMapper;
      this.permissionService = permissionService;
      this.officialSiteClient = officialSiteClient;
      this.authMapper = authMapper;
   }
}
