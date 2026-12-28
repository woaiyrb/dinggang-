package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.enums.ArticleStatus;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.pojo.AuditRecord;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.mapper.ArticleAuditMapper;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.service.ArticleAiReviewService;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleAiReviewServiceImpl implements ArticleAiReviewService {

    private static final String BIZ_TYPE_ARTICLE = "article";
    private static final long SYSTEM_AUDITOR_ID = 1L;
    private static final int AI_AUDIT_STEP = 0;
    private static final int ACTION_PASS = 1;
    private static final int ACTION_RETURN = 2;
    private static final int ACTION_REJECT = 3;
    private static final String AI_FAILURE_COMMENT =
        "AI 内容检测服务异常，稿件已自动退回草稿箱，可编辑后重新提交。";
    private static final String AI_INTERRUPTED_COMMENT =
        "AI 内容检测任务因服务重启中断，稿件已自动退回草稿箱，可编辑后重新提交。";

    private final ArticleMapper articleMapper;
    private final ArticleAuditMapper articleAuditMapper;
    private final ContentGuardService contentGuardService;
    private final NotificationMapper notificationMapper;
    private final org.springframework.context.ApplicationEventPublisher applicationEventPublisher;
    private final cn.edu.hebtu.publicity.mapper.AuditPermissionMapper auditPermissionMapper;
    private final cn.edu.hebtu.publicity.service.INotificationService notificationService;

    private final ObjectMapper objectMapper;

    @Async
    @Override
    @Transactional
    public void reviewArticleAsync(Long articleId) {
        if (articleId == null) {
            return;
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null || !Integer.valueOf(ArticleStatus.AI_REVIEWING.getCode()).equals(article.getStatus())) {
            return;
        }
        try {
            ContentCheckRequest request = new ContentCheckRequest();
            request.setTitle(article.getTitle());
            request.setContent(article.getContent());
            request.setCategoryId(article.getCategoryId());
            ContentCheckResult result = contentGuardService.check(request);
            String resultJson = objectMapper.writeValueAsString(result);
            if (result.isPassed()) {
                transitionFromAiReviewing(articleId, ArticleStatus.PENDING_REVIEW.getCode());
                recordAiAudit(
                    article,
                    ACTION_PASS,
                    ArticleStatus.PENDING_REVIEW.getCode(),
                    "AI 内容审核通过，进入三审三校流程",
                    resultJson
                );
                notifyAuthor(article, "内容检测通过", "你的稿件《" + article.getTitle() + "》已通过内容检测，现已进入三审三校流程。");
                
                // 通知一审人员
                notifyNextAuditors(article, ArticleStatus.PENDING_REVIEW.getCode());
                return;
            }
            String advice = summarizeIssues(result);
            transitionFromAiReviewing(articleId, ArticleStatus.REJECTED.getCode());
            recordAiAudit(
                article,
                ACTION_REJECT,
                ArticleStatus.REJECTED.getCode(),
                "AI 内容审核未通过。" + advice,
                resultJson
            );
            notifyAuthor(article, "内容检测未通过", "你的稿件《" + article.getTitle() + "》未通过内容检测，请修改后重新提交。" + advice);
        } catch (Exception exception) {
            returnToDraftAfterAiFailure(article, exception);
        }
    }

    @Override
    @Transactional
    public void recoverInterruptedReviews() {
        LocalDateTime startupCutoff = LocalDateTime.now();
        List<Article> interruptedArticles = articleMapper.selectAiReviewingBefore(startupCutoff);
        int recovered = 0;
        for (Article article : interruptedArticles) {
            if (!returnToDraft(article, AI_INTERRUPTED_COMMENT)) {
                continue;
            }
            recovered++;
            notifyAuthorSafely(
                article,
                "内容检测异常，已退回草稿箱",
                "你的稿件《" + article.getTitle() + "》因内容检测任务中断已退回草稿箱，请重新编辑提交。"
            );
        }
        if (recovered > 0) {
            log.warn("Recovered interrupted AI reviews to draft on startup. recoveredCount={}", recovered);
        }
    }

    private void returnToDraftAfterAiFailure(Article article, Exception exception) {
        log.warn("Article content guard failed, returning article to draft. articleId={}", article.getId(), exception);
        if (!returnToDraft(article, AI_FAILURE_COMMENT)) {
            return;
        }
        notifyAuthorSafely(
            article,
            "内容检测异常，已退回草稿箱",
            "你的稿件《" + article.getTitle() + "》因内容检测服务异常已退回草稿箱，请稍后重新提交。"
        );
    }

    private boolean returnToDraft(Article article, String comment) {
        try {
            transitionFromAiReviewing(article.getId(), ArticleStatus.DRAFT.getCode());
            recordAiAudit(
                article,
                ACTION_RETURN,
                ArticleStatus.DRAFT.getCode(),
                comment,
                null
            );
            return true;
        } catch (Exception returnException) {
            log.error("Failed to return article to draft after AI review interruption. articleId={}", article.getId(), returnException);
            return false;
        }
    }

    private void notifyAuthorSafely(Article article, String title, String content) {
        try {
            notifyAuthor(article, title, content);
        } catch (Exception exception) {
            log.error("Failed to notify author after article returned to draft. articleId={}", article.getId(), exception);
        }
    }

    private void transitionFromAiReviewing(Long articleId, int toStatus) {
        int updated = articleAuditMapper.updateArticleStatus(
            articleId,
            ArticleStatus.AI_REVIEWING.getCode(),
            toStatus
        );
        if (updated != 1) {
            throw new IllegalStateException("稿件状态已变化，取消本次 AI 审核结果写入");
        }
    }

    private String summarizeIssues(ContentCheckResult result) {
        if (result == null || result.getIssues() == null || result.getIssues().isEmpty()) {
            return "";
        }
        String summary = result.getIssues().stream()
            .limit(5)
            .map(this::formatIssue)
            .filter(StringUtils::hasText)
            .collect(Collectors.joining("；"));
        return StringUtils.hasText(summary) ? "修改建议：" + summary : "";
    }

    private String formatIssue(ContentCheckIssueVO issue) {
        if (issue == null) {
            return null;
        }
        if (StringUtils.hasText(issue.getText())) {
            String detail = "命中片段“" + issue.getText() + "”";
            if (StringUtils.hasText(issue.getRule())) {
                detail += "，违反规则“" + issue.getRule() + "”";
            }
            if (StringUtils.hasText(issue.getSuggestion())) {
                detail += "，建议：" + issue.getSuggestion();
            }
            return detail;
        }
        if (StringUtils.hasText(issue.getMessage())) {
            return issue.getMessage();
        }
        return issue.getText();
    }

    private void notifyAuthor(Article article, String title, String content) {
        if (article == null || article.getAuthorId() == null) {
            return;
        }
        notificationService.createNotification(article.getAuthorId(), title, content, BIZ_TYPE_ARTICLE, article.getId());
        
        java.util.Map<String, String> wechatParams = new java.util.HashMap<>();
        wechatParams.put("thing1", article.getTitle().length() > 20 ? article.getTitle().substring(0, 17) + "..." : article.getTitle());
        wechatParams.put("phrase2", title.contains("未通过") ? "检测不通过" : "检测通过");
        wechatParams.put("thing3", content.length() > 20 ? content.substring(0, 17) + "..." : content);
        wechatParams.put("time3", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        
        applicationEventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatNotifyEvent(
                this,
                cn.edu.hebtu.publicity.entity.enums.WechatNotifyType.AUDIT_RESULT,
                java.util.Set.of(article.getAuthorId()),
                wechatParams,
                "/pages/article/detail?id=" + article.getId()
        ));
    }

    private void notifyNextAuditors(Article article, int toStatus) {
        java.util.List<Long> nextAuditorIds = auditPermissionMapper.selectUserIdsByLevelAndTeam(toStatus, article.getTeamId());
        if (nextAuditorIds != null && !nextAuditorIds.isEmpty()) {
            String nextTitle = "有新的待审核稿件 (" + ArticleStatus.statusText(toStatus) + ")";
            String nextContent = "稿件《" + article.getTitle() + "》已通过内容检测，已流转至" + ArticleStatus.statusText(toStatus) + "阶段，请及时登录系统进行处理。";

            nextAuditorIds.forEach(nextAuditorId -> notificationService.createNotification(
                    nextAuditorId,
                    nextTitle,
                    nextContent,
                    "ARTICLE_AUDIT_TODO",
                    article.getId()
            ));

            java.util.Map<String, String> nextWechatParams = new java.util.HashMap<>();
            nextWechatParams.put("thing1", article.getTitle().length() > 20 ? article.getTitle().substring(0, 17) + "..." : article.getTitle());
            nextWechatParams.put("phrase2", "待审核");
            nextWechatParams.put("thing3", nextContent.length() > 20 ? nextContent.substring(0, 17) + "..." : nextContent);
            nextWechatParams.put("time3", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

            applicationEventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatNotifyEvent(
                    this,
                    cn.edu.hebtu.publicity.entity.enums.WechatNotifyType.AUDIT_RESULT,
                    new java.util.LinkedHashSet<>(nextAuditorIds),
                    nextWechatParams,
                    "/pages/article/detail?id=" + article.getId()
            ));
        }
    }

    private void recordAiAudit(Article article, int action, int toStatus, String comment, String resultJson) {
        if (article == null || article.getId() == null) {
            return;
        }
        AuditRecord record = new AuditRecord();
        record.setArticleId(article.getId());
        record.setAuditorId(SYSTEM_AUDITOR_ID);
        record.setAuditStep(AI_AUDIT_STEP);
        record.setAction(action);
        record.setFromStatus(ArticleStatus.AI_REVIEWING.getCode());
        record.setToStatus(toStatus);
        record.setComment(comment);
        record.setResultJson(resultJson);
        articleAuditMapper.insertAuditRecord(record);
    }
}
