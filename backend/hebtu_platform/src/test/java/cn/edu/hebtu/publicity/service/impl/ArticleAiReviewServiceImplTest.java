package cn.edu.hebtu.publicity.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.entity.enums.ArticleStatus;
import cn.edu.hebtu.publicity.entity.enums.CheckType;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.pojo.AuditRecord;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.mapper.ArticleAuditMapper;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import cn.edu.hebtu.publicity.service.INotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class ArticleAiReviewServiceImplTest {

    @Test
    void shouldRejectAndPersistStructuredAiResult() throws Exception {
        ArticleMapper articleMapper = mock(ArticleMapper.class);
        ArticleAuditMapper articleAuditMapper = mock(ArticleAuditMapper.class);
        ContentGuardService contentGuardService = mock(ContentGuardService.class);
        NotificationMapper notificationMapper = mock(NotificationMapper.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        AuditPermissionMapper auditPermissionMapper = mock(AuditPermissionMapper.class);
        INotificationService notificationService = mock(INotificationService.class);
        ObjectMapper objectMapper = new ObjectMapper();
        ArticleAiReviewServiceImpl service = new ArticleAiReviewServiceImpl(
            articleMapper,
            articleAuditMapper,
            contentGuardService,
            notificationMapper,
            eventPublisher,
            auditPermissionMapper,
            notificationService,
            objectMapper
        );

        Article article = new Article();
        article.setId(88L);
        article.setAuthorId(7L);
        article.setTeamId(3L);
        article.setCategoryId(2L);
        article.setTitle("测试稿件");
        article.setContent("<p>命中的原文</p>");
        article.setStatus(ArticleStatus.AI_REVIEWING.getCode());
        when(articleMapper.selectById(88L)).thenReturn(article);
        when(articleAuditMapper.updateArticleStatus(
            88L,
            ArticleStatus.AI_REVIEWING.getCode(),
            ArticleStatus.REJECTED.getCode()
        )).thenReturn(1);

        ContentCheckIssueVO issue = new ContentCheckIssueVO();
        issue.setType(CheckType.SENSITIVE_WORD);
        issue.setRuleId(12L);
        issue.setRule("不得使用侮辱性表达");
        issue.setText("命中的原文");
        issue.setSuggestion("请修改措辞");
        ContentCheckResult result = new ContentCheckResult();
        result.addIssue(issue);
        when(contentGuardService.check(any())).thenReturn(result);

        service.reviewArticleAsync(88L);

        verify(articleAuditMapper).updateArticleStatus(
            88L,
            ArticleStatus.AI_REVIEWING.getCode(),
            ArticleStatus.REJECTED.getCode()
        );
        ArgumentCaptor<AuditRecord> recordCaptor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(articleAuditMapper).insertAuditRecord(recordCaptor.capture());
        AuditRecord record = recordCaptor.getValue();
        assertThat(record.getAction()).isEqualTo(3);
        assertThat(record.getToStatus()).isEqualTo(ArticleStatus.REJECTED.getCode());
        assertThat(record.getComment()).contains("命中的原文", "不得使用侮辱性表达");
        assertThat(objectMapper.readTree(record.getResultJson()).path("issues").path(0).path("rule_id").asLong())
            .isEqualTo(12L);
    }

    @Test
    void shouldReturnArticleToDraftWhenAiReviewFails() {
        ArticleMapper articleMapper = mock(ArticleMapper.class);
        ArticleAuditMapper articleAuditMapper = mock(ArticleAuditMapper.class);
        ContentGuardService contentGuardService = mock(ContentGuardService.class);
        NotificationMapper notificationMapper = mock(NotificationMapper.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        AuditPermissionMapper auditPermissionMapper = mock(AuditPermissionMapper.class);
        INotificationService notificationService = mock(INotificationService.class);
        ArticleAiReviewServiceImpl service = new ArticleAiReviewServiceImpl(
            articleMapper,
            articleAuditMapper,
            contentGuardService,
            notificationMapper,
            eventPublisher,
            auditPermissionMapper,
            notificationService,
            new ObjectMapper()
        );

        Article article = new Article();
        article.setId(99L);
        article.setAuthorId(7L);
        article.setTeamId(3L);
        article.setCategoryId(2L);
        article.setTitle("超时稿件");
        article.setContent("<p>正文</p>");
        article.setStatus(ArticleStatus.AI_REVIEWING.getCode());
        when(articleMapper.selectById(99L)).thenReturn(article);
        when(contentGuardService.check(any())).thenThrow(new IllegalStateException("AI request timed out"));
        when(articleAuditMapper.updateArticleStatus(
            99L,
            ArticleStatus.AI_REVIEWING.getCode(),
            ArticleStatus.DRAFT.getCode()
        )).thenReturn(1);

        service.reviewArticleAsync(99L);

        verify(articleAuditMapper).updateArticleStatus(
            99L,
            ArticleStatus.AI_REVIEWING.getCode(),
            ArticleStatus.DRAFT.getCode()
        );
        ArgumentCaptor<AuditRecord> recordCaptor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(articleAuditMapper).insertAuditRecord(recordCaptor.capture());
        AuditRecord record = recordCaptor.getValue();
        assertThat(record.getAction()).isEqualTo(2);
        assertThat(record.getFromStatus()).isEqualTo(ArticleStatus.AI_REVIEWING.getCode());
        assertThat(record.getToStatus()).isEqualTo(ArticleStatus.DRAFT.getCode());
        assertThat(record.getComment()).contains("自动退回草稿箱");
        assertThat(record.getResultJson()).isNull();
        verify(notificationService).createNotification(
            eq(7L),
            eq("内容检测异常，已退回草稿箱"),
            eq("你的稿件《超时稿件》因内容检测服务异常已退回草稿箱，请稍后重新提交。"),
            eq("article"),
            eq(99L)
        );
    }

    @Test
    void shouldRecoverInterruptedAiReviewToDraftOnStartup() {
        ArticleMapper articleMapper = mock(ArticleMapper.class);
        ArticleAuditMapper articleAuditMapper = mock(ArticleAuditMapper.class);
        INotificationService notificationService = mock(INotificationService.class);
        ArticleAiReviewServiceImpl service = new ArticleAiReviewServiceImpl(
            articleMapper,
            articleAuditMapper,
            mock(ContentGuardService.class),
            mock(NotificationMapper.class),
            mock(ApplicationEventPublisher.class),
            mock(AuditPermissionMapper.class),
            notificationService,
            new ObjectMapper()
        );

        Article article = new Article();
        article.setId(101L);
        article.setAuthorId(8L);
        article.setTitle("中断稿件");
        article.setStatus(ArticleStatus.AI_REVIEWING.getCode());
        when(articleMapper.selectAiReviewingBefore(any(LocalDateTime.class))).thenReturn(List.of(article));
        when(articleAuditMapper.updateArticleStatus(
            101L,
            ArticleStatus.AI_REVIEWING.getCode(),
            ArticleStatus.DRAFT.getCode()
        )).thenReturn(1);

        service.recoverInterruptedReviews();

        verify(articleAuditMapper).updateArticleStatus(
            101L,
            ArticleStatus.AI_REVIEWING.getCode(),
            ArticleStatus.DRAFT.getCode()
        );
        ArgumentCaptor<AuditRecord> recordCaptor = ArgumentCaptor.forClass(AuditRecord.class);
        verify(articleAuditMapper).insertAuditRecord(recordCaptor.capture());
        assertThat(recordCaptor.getValue().getComment()).contains("服务重启中断", "自动退回草稿箱");
        verify(notificationService).createNotification(
            eq(8L),
            eq("内容检测异常，已退回草稿箱"),
            eq("你的稿件《中断稿件》因内容检测任务中断已退回草稿箱，请重新编辑提交。"),
            eq("article"),
            eq(101L)
        );
    }
}
