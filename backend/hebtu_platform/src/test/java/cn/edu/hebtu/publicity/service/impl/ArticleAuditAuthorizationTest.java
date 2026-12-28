package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.dto.AuditProcessRequest;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import cn.edu.hebtu.publicity.service.IAuditPermissionService;
import cn.edu.hebtu.publicity.service.INotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.ApplicationEventPublisher;

class ArticleAuditAuthorizationTest {
    private final ArticleAuditMapper records = mock(ArticleAuditMapper.class);
    private final ArticleMapper articles = mock(ArticleMapper.class);
    private final UserMapper users = mock(UserMapper.class);
    private final IAuditPermissionService grants = mock(IAuditPermissionService.class);
    private final INotificationService notifications = mock(INotificationService.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final ArticleAuditServiceImpl service = new ArticleAuditServiceImpl(records, notifications,
            new AuthProperties(), grants, mock(AuditPermissionMapper.class), articles, users,
            mock(TeamMapper.class), mock(CategoryMapper.class), events, new ObjectMapper());
    private UserVO actor;
    private Article article;

    @BeforeEach
    void setUp() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").teamId(999L).build());
        actor = new UserVO();
        actor.setId(7L);
        actor.setRoleCode("STUDENT");
        actor.setStatus(1);
        actor.setTeamId(3L);
        when(users.selectUserVoById(7L)).thenReturn(actor);
        article = new Article();
        article.setId(11L);
        article.setAuthorId(8L);
        article.setTeamId(3L);
        article.setStatus(7);
        when(articles.selectById(11L)).thenReturn(article);
        when(grants.getPermissionsByUserId(7L)).thenReturn(List.of());
        when(records.selectRecords(any(), any(), anyInt(), anyInt())).thenReturn(List.of());
        when(records.selectRecordCount(any(), any())).thenReturn(0L);
    }

    @AfterEach
    void clearContext() {
        UserContext.clear();
    }

    @Test
    void unauthenticatedRequestCannotReadRecords() {
        UserContext.clear();
        code(401, () -> service.listRecords(1, 10, 11L));
        verifyNoInteractions(records, articles, users);
    }

    @Test
    void studentCannotEnumerateAllRecordsOrReadOtherPublishedArticleComments() {
        code(403, () -> service.listRecords(1, 10, null));
        code(403, () -> service.listRecords(1, 10, 11L));
        verifyNoInteractions(records);
    }

    @Test
    void authorCanReadEntireReviewHistoryOfOwnUnpublishedArticle() {
        article.setAuthorId(7L);
        article.setStatus(8);
        AuditRecordVO review = new AuditRecordVO();
        review.setComment("退回说明");
        when(records.selectRecords(11L, null, 0, 100)).thenReturn(List.of(review));
        when(records.selectRecordCount(11L, null)).thenReturn(1L);
        var page = service.listRecords(1, 500, 11L);
        assertEquals(100, page.getPageSize());
        assertEquals(1L, page.getTotal());
        assertEquals("退回说明", page.getItems().get(0).getComment());
        verifyNoInteractions(grants);
    }

    @Test
    void teacherWithoutExplicitAuditGrantCannotReadOtherAuthorsReviewHistory() {
        actor.setRoleCode("TEACHER");
        code(403, () -> service.listRecords(1, 10, 11L));
        verifyNoInteractions(records);
    }

    @Test
    void scopedReviewerCannotReadAnotherTeamOrEnumerateAllRecords() {
        grant(2, 4L);
        code(403, () -> service.listRecords(1, 10, 11L));
        code(403, () -> service.listRecords(1, 10, null));
        verifyNoInteractions(records);
    }

    @Test
    void scopedOrGlobalReviewerMayReadAuthorizedArticleWithoutItsOwnCurrentStage() {
        grant(1, 3L);
        service.listRecords(1, 10, 11L);
        grant(3, null);
        service.listRecords(1, 10, 11L);
        verify(records, times(2)).selectRecords(11L, null, 0, 10);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ADMIN", "SYSTEM_ADMIN"})
    void activeCentralAdministratorCanListAllRecords(String role) {
        actor.setRoleCode(role);
        service.listRecords(2, 20, null);
        verify(records).selectRecords(null, null, 20, 20);
        verifyNoInteractions(articles, grants);
    }

    @ParameterizedTest
    @ValueSource(strings = {"PROPAGANDA_ADMIN", "DEPARTMENT_ADMIN", "STUDENT_ADMIN"})
    void TeamAdministratorAliasDoesNotGrantGlobalAuditHistory(String role) {
        actor.setRoleCode(role);
        code(403, () -> service.listRecords(1, 10, null));
        code(403, () -> service.listRecords(1, 10, 11L));
        verifyNoInteractions(records);
    }

    @Test
    void missingInvalidArticleAndOverflowFailBeforeReadingHistory() {
        code(400, () -> service.listRecords(1, 10, 0L));
        code(404, () -> service.listRecords(1, 10, 12L));
        actor.setRoleCode("ADMIN");
        code(400, () -> service.listRecords(Integer.MAX_VALUE, 100, null));
        verifyNoInteractions(records);
    }

    @Test
    void staleAdminTokenCannotReadAllRecordsOrAuditAfterDemotion() {
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("ADMIN").build());
        article.setStatus(1);
        code(403, () -> service.listRecords(1, 10, null));
        code(403, () -> service.processAudit(request()));
        verifyNoInteractions(records, notifications, events);
    }

    @Test
    void disabledAccountCannotReadOwnHistoryListTodosOrProcessEvenWithGrant() {
        article.setAuthorId(7L);
        actor.setStatus(0);
        grant(1, null);
        code(403, () -> service.listRecords(1, 10, 11L));
        code(403, () -> service.listTodos(1, 10, null, null, null));
        code(403, () -> service.processAudit(request()));
        verifyNoInteractions(records, articles, grants, notifications, events);
    }

    @Test
    void levelZeroDoesNotGrantPrivateRecordsOrManualAuditTodoAccess() {
        grant(0, null);
        code(403, () -> service.listRecords(1, 10, 11L));
        assertTrue(service.listTodos(1, 10, null, null, null).getItems().isEmpty());
        verify(articles, never()).selectAuditTodos(any(), any(), any(), any(), anyInt(), anyInt());
        verifyNoInteractions(records);
    }

    @Test
    void authorizedReviewerMayAdvanceOnlyItsAssignedStageAndTeam() {
        article.setStatus(1);
        grant(1, 4L);
        code(403, () -> service.processAudit(request()));
        grant(2, 3L);
        code(403, () -> service.processAudit(request()));
        grant(1, 3L);
        when(records.updateArticleStatus(11L, 1, 2)).thenReturn(1);
        service.processAudit(request());
        verify(records).updateArticleStatus(11L, 1, 2);
        verify(records).insertAuditRecord(argThat(record -> record.getAuditorId().equals(7L)
                && record.getArticleId().equals(11L) && record.getToStatus().equals(2)));
        verifyNoInteractions(notifications, events);
    }

    private void grant(int level, Long teamId) {
        when(grants.getPermissionsByUserId(7L)).thenReturn(List.of(AuditPermission.builder()
                .userId(7L).auditLevel(level).targetTeamId(teamId).build()));
    }

    private AuditProcessRequest request() {
        AuditProcessRequest request = new AuditProcessRequest();
        request.setArticleId(11L);
        request.setAction(1);
        request.setNotifyRelatedAuditors(false);
        return request;
    }

    private void code(int expected, org.junit.jupiter.api.function.Executable operation) {
        assertEquals(expected, assertThrows(BusinessException.class, operation).getCode());
    }
}
