package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import cn.edu.hebtu.publicity.exception.BusinessException;
import org.junit.jupiter.api.Test;

class ArticleAuditFlowTest {

    @Test
    void defaultsToReturningToAuthorForBackwardCompatibility() {
        assertEquals(8, ArticleAuditServiceImpl.resolveReturnStatus(null, 2));
        assertEquals(8, ArticleAuditServiceImpl.resolveReturnStatus(0, 2));
    }

    @Test
    void acceptsAnyAuditLevelNotHigherThanCurrentLevel() {
        assertEquals(1, ArticleAuditServiceImpl.resolveReturnStatus(1, 2));
        assertEquals(2, ArticleAuditServiceImpl.resolveReturnStatus(2, 2));
        assertEquals(4, ArticleAuditServiceImpl.resolveReturnStatus(4, 5));
    }

    @Test
    void rejectsInvalidReturnLevels() {
        assertThrows(BusinessException.class,
                () -> ArticleAuditServiceImpl.resolveReturnStatus(-1, 2));
        assertThrows(BusinessException.class,
                () -> ArticleAuditServiceImpl.resolveReturnStatus(3, 2));
    }
}
