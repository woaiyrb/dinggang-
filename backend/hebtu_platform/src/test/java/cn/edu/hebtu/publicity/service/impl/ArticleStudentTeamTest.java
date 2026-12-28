package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.ArticleSaveRequest;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.pojo.BusCategory;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import cn.edu.hebtu.publicity.service.ArticleAiReviewService;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.utils.WechatMpUtils;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ArticleStudentTeamTest {
    private final ArticleMapper articles = mock(ArticleMapper.class);
    private final CategoryMapper categories = mock(CategoryMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final TeamMapper teams = mock(TeamMapper.class);
    private final ContentGuardService contentGuard = mock(ContentGuardService.class);
    private final ArticleAiReviewService aiReview = mock(ArticleAiReviewService.class);
    private final ArticleServiceImpl service = new ArticleServiceImpl(articles, categories, users, teams,
        contentGuard, aiReview, mock(FileStorageService.class), mock(ArticleAuditMapper.class),
        mock(ArticlePublishMapper.class), mock(WechatMpUtils.class));
    private UserVO student;
    private SysTeam team;

    @BeforeEach
    void setUp() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").teamId(999L).build());
        student = new UserVO();
        student.setId(7L);
        student.setRoleCode("STUDENT");
        student.setStatus(1);
        student.setTeamId(3L);
        when(users.selectUserVoById(7L)).thenReturn(student);
        team = new SysTeam();
        team.setId(3L);
        team.setStatus(1);
        when(teams.selectById(3L)).thenReturn(team);
        BusCategory category = new BusCategory();
        category.setStatus(1);
        when(categories.selectById(2L)).thenReturn(category);
        ContentCheckResult content = new ContentCheckResult();
        content.setCleanedContent("<p>正文</p>");
        when(contentGuard.checkBasic(any())).thenReturn(content);
        when(articles.insert(any())).thenAnswer(invocation -> {
            invocation.getArgument(0, Article.class).setId(42L);
            return 1;
        });
        when(articles.updateDraft(any())).thenReturn(1);
    }

    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void newStudentSubmissionUsesCurrentDatabaseTeamAndAutomaticAiStage() {
        ArticleSaveRequest request = request();
        request.setIsSubmit(true);
        assertEquals(42L, service.saveArticle(request));
        verify(articles).insert(argThat(article -> article.getAuthorId().equals(7L)
            && article.getTeamId().equals(3L) && article.getStatus().equals(10)));
        verify(aiReview).reviewArticleAsync(42L);
        verify(teams, never()).selectActiveOptions();
    }

    @Test
    void unboundOrDisabledTeamNeverFallsBackToAnotherTeam() {
        student.setTeamId(null);
        assertEquals(400, assertThrows(BusinessException.class, () -> service.saveArticle(request())).getCode());
        student.setTeamId(3L);
        team.setStatus(0);
        assertEquals(400, assertThrows(BusinessException.class, () -> service.saveArticle(request())).getCode());
        verify(articles, never()).insert(any());
        verify(teams, never()).selectActiveOptions();
    }

    @Test
    void editingExistingDraftUpdatesItsTeamAfterTeacherReassignment() {
        when(articles.selectMineById(42L, 7L)).thenReturn(draft());
        service.updateArticle(42L, request());
        verify(articles).updateDraft(argThat(article -> article.getTeamId().equals(3L)));
    }

    @Test
    void directSubmissionRefreshesOldDraftTeamBeforeAiReview() {
        when(articles.selectMineById(42L, 7L)).thenReturn(draft());
        when(articles.selectAssets(42L)).thenReturn(List.of());
        when(articles.updateSubmissionTeam(42L, 7L, 3L)).thenReturn(1);
        service.submitArticle(42L);
        var order = inOrder(articles, aiReview);
        order.verify(articles).updateSubmissionTeam(42L, 7L, 3L);
        order.verify(articles).updateStatus(42L, 7L, 10);
        order.verify(aiReview).reviewArticleAsync(42L);
    }

    @Test
    void disabledStudentCannotReuseOldTokenToSubmit() {
        student.setStatus(0);
        assertEquals(403, assertThrows(BusinessException.class, () -> service.saveArticle(request())).getCode());
        verify(articles, never()).insert(any());
    }

    @Test
    void nonStudentLegacyTeamFallbackRemainsAvailable() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("TEACHER").build());
        student.setRoleCode("TEACHER");
        student.setTeamId(null);
        when(users.selectById(7L)).thenReturn(new SysUser());
        TeamVO fallback = new TeamVO();
        fallback.setId(4L);
        when(teams.selectActiveOptions()).thenReturn(List.of(fallback));
        service.saveArticle(request());
        verify(articles).insert(argThat(article -> article.getTeamId().equals(4L)));
    }

    @Test
    void partialDraftDoesNotEnterReviewOrInventACategory() {
        ArticleSaveRequest partial = request();
        partial.setTitle(null);
        partial.setCategoryId(null);
        service.saveArticle(partial);
        verify(articles).insert(argThat(a -> a.getCategoryId() == null && a.getTitle().isEmpty() && a.getStatus() == 0));
        partial.setIsSubmit(true);
        assertThrows(BusinessException.class, () -> service.saveArticle(partial));
        Article incomplete = draft();
        incomplete.setCategoryId(null);
        when(articles.selectMineById(42L, 7L)).thenReturn(incomplete);
        assertThrows(BusinessException.class, () -> service.submitArticle(42L));
        verify(aiReview, never()).reviewArticleAsync(42L);
    }

    private ArticleSaveRequest request() {
        ArticleSaveRequest request = new ArticleSaveRequest();
        request.setTitle("学生个人稿件");
        request.setContent("<p>正文</p>");
        request.setCategoryId(2L);
        request.setType(1);
        request.setIsSubmit(false);
        return request;
    }

    private Article draft() {
        Article article = new Article();
        article.setId(42L);
        article.setAuthorId(7L);
        article.setTeamId(999L);
        article.setTitle("学生个人稿件");
        article.setContent("<p>正文</p>");
        article.setCategoryId(2L);
        article.setType(1);
        article.setStatus(0);
        return article;
    }
}
