package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.entity.pojo.ArticleAnnotation;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleAnnotationMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.PermissionService;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import org.junit.jupiter.api.Test;

class ArticleAnnotationPermissionTest {
    private final ArticleAnnotationMapper mapper = mock(ArticleAnnotationMapper.class);
    private final PermissionService permissions = mock(PermissionService.class);
    private final ArticleAnnotationServiceImpl service = new ArticleAnnotationServiceImpl(
        mapper, mock(SensitiveAiCheckService.class), permissions);

    @Test
    void adminRouteCannotGrantManagementAuthorityByItself() {
        doThrow(new BusinessException(ResultCode.FORBIDDEN)).when(permissions).requireAdmin();
        assertEquals(403, assertThrows(BusinessException.class,
            () -> service.deleteAnnotation(1L, 2L, 3L, true)).getCode());
        verifyNoInteractions(mapper);
    }

    @Test
    void userRouteStillOnlyDeletesItsOwnAnnotation() {
        when(mapper.countPublishedArticle(1L)).thenReturn(1L);
        ArticleAnnotation annotation = new ArticleAnnotation();
        annotation.setId(2L);
        annotation.setArticleId(1L);
        annotation.setUserId(3L);
        when(mapper.selectById(2L)).thenReturn(annotation);
        assertEquals(403, assertThrows(BusinessException.class,
            () -> service.deleteAnnotation(1L, 2L, 4L, false)).getCode());
        verify(mapper, never()).deleteById(2L);
        service.deleteAnnotation(1L, 2L, 3L, false);
        verify(mapper).deleteById(2L);
        verifyNoInteractions(permissions);
    }

    @Test
    void authorizedAdministratorCanModerateAnotherUsersAnnotation() {
        when(mapper.countPublishedArticle(1L)).thenReturn(1L);
        ArticleAnnotation annotation = new ArticleAnnotation();
        annotation.setId(2L);
        annotation.setArticleId(1L);
        annotation.setUserId(3L);
        when(mapper.selectById(2L)).thenReturn(annotation);
        service.deleteAnnotation(1L, 2L, 4L, true);
        verify(permissions).requireAdmin();
        verify(mapper).deleteById(2L);
    }
}
