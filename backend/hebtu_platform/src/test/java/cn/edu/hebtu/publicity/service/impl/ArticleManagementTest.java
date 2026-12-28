package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticlePublishMapper;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.AuditPermissionMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.INotificationService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArticleManagementTest {
    private final ArticlePublishMapper mapper = mock(ArticlePublishMapper.class);
    private final AuthMapper accounts = mock(AuthMapper.class);
    private final AuditPermissionMapper auditPermissions = mock(AuditPermissionMapper.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final INotificationService notifications = mock(INotificationService.class);
    private ArticlePublishServiceImpl service;

    @BeforeEach
    void setUp() {
        AuthProperties auth = new AuthProperties();
        auth.setEnabled(true);
        service = new ArticlePublishServiceImpl(mapper, null, null, notifications, null, null,
            auth, null, auditPermissions, permissions, null, accounts);
        when(accounts.selectAuthUserById(1L)).thenReturn(account(1L, "ADMIN", null));
        when(accounts.selectAuthUserById(2L)).thenReturn(account(2L, "TEACHER", 7L));
        UserContext.set(CurrentUser.builder().userId(1L).roleCode("ADMIN").build());
    }

    @AfterEach
    void clearUser() {
        UserContext.clear();
    }

    @Test
    void includesTheWholeEndDateAndKeepsListAndCountFiltersAligned() {
        LocalDate start = LocalDate.of(2026, 9, 1);
        LocalDate end = LocalDate.of(2026, 9, 15);
        service.listArticles(2, 10, -1, 7L, 3L, " 稿件 ", start, end);
        verify(mapper).selectArticles(-1, 7L, 3L, "稿件", start.atStartOfDay(), end.plusDays(1).atStartOfDay(), 10, 10);
        verify(mapper).selectArticleCount(-1, 7L, 3L, "稿件", start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    }

    @Test
    void noDatesPreservesTheUnfilteredQuery() {
        service.listArticles(null, null, null, null, null, null, null, null);
        verify(mapper).selectArticles(null, null, null, null, null, null, 0, 10);
        verify(mapper).selectArticleCount(null, null, null, null, null, null);
    }

    @Test
    void rejectsReversedDateRangeBeforeQuerying() {
        BusinessException error = assertThrows(BusinessException.class, () -> service.listArticles(
            1, 10, null, null, null, null, LocalDate.of(2026, 9, 15), LocalDate.of(2026, 9, 1)));
        assertEquals(400, error.getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void dateFilterPreservesTeacherTeamScope() {
        UserContext.set(CurrentUser.builder().userId(2L).roleCode("TEACHER").teamId(7L).build());
        when(auditPermissions.selectListByUserId(2L)).thenReturn(List.of());
        LocalDate day = LocalDate.of(2026, 9, 15);
        service.listArticles(1, 10, null, null, null, null, day, null);
        verify(mapper).selectArticles(null, 7L, null, null, day.atStartOfDay(), null, 0, 10);
        assertThrows(BusinessException.class, () -> service.listArticles(1, 10, null, 8L, null, null, day, null));
    }

    @Test
    void rejectedAdministratorCheckPreventsAnyDeletionOrNotification() {
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(permissions).requireAdmin();
        assertThrows(BusinessException.class, () -> service.deleteArticle(11L, 2L));
        verifyNoInteractions(mapper, notifications);
    }

    @Test
    void oldAdministratorClaimDoesNotExposeArticlesAfterDemotion() {
        when(accounts.selectAuthUserById(1L)).thenReturn(account(1L, "STUDENT", 7L));
        when(auditPermissions.selectListByUserId(1L)).thenReturn(List.of());
        assertEquals(403, assertThrows(BusinessException.class,
            () -> service.listArticles(1, 10, null, null, null, null, null, null)).getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void disabledAccountCannotListArticlesWithAnOldToken() {
        AuthUserPO disabled = account(1L, "ADMIN", null);
        disabled.setUserStatus(0);
        when(accounts.selectAuthUserById(1L)).thenReturn(disabled);
        assertEquals(403, assertThrows(BusinessException.class,
            () -> service.listArticles(1, 10, null, null, null, null, null, null)).getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void notifiesTheAuthorFromTheRecordLoadedBeforeDeletion() {
        AuditArticleVO article = new AuditArticleVO();
        article.setId(11L);
        article.setAuthorId(3L);
        article.setTitle("历史稿件");
        when(mapper.selectArticleDetail(11L)).thenReturn(article);
        when(mapper.deleteArticle(11L)).thenReturn(1);
        service.deleteArticle(11L, 1L);
        verify(permissions).requireAdmin();
        verify(notifications).createNotification(eq(3L), anyString(), contains("历史稿件"), eq("ARTICLE_DELETE"), eq(11L));
        verify(mapper, never()).selectArticleAuthorId(anyLong());
    }

    private AuthUserPO account(Long id, String role, Long teamId) {
        AuthUserPO user = new AuthUserPO();
        user.setId(id);
        user.setRoleCode(role);
        user.setTeamId(teamId);
        user.setUserStatus(1);
        user.setRoleStatus(1);
        return user;
    }
}
