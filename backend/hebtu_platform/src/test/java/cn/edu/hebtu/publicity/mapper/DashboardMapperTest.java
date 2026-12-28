package cn.edu.hebtu.publicity.mapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Select;
import org.junit.jupiter.api.Test;

class DashboardMapperTest {

    @Test
    void statusDistributionUsesCurrentArticleStatusBuckets() throws NoSuchMethodException {
        Select select = DashboardMapper.class
            .getMethod("selectStatusDistribution", LocalDateTime.class, LocalDateTime.class)
            .getAnnotation(Select.class);
        String sql = String.join(" ", select.value()).replaceAll("\\s+", " ");

        assertTrue(sql.contains("WHEN status IN (6, 7) THEN 6"));
        assertTrue(sql.contains("WHEN status IN (6, 7) THEN '已通过'"));
        assertTrue(sql.contains("WHEN status IN (8, 9) THEN 8"));
        assertTrue(sql.contains("WHEN status IN (8, 9) THEN '未通过'"));
        assertTrue(sql.contains("WHEN status BETWEEN 1 AND 5 THEN '待审核'"));
        assertFalse(sql.contains("WHEN status = 7 THEN '未通过'"));
    }

    @Test
    void teamRankingCountsApprovedAndPublishedArticlesAsApproved() throws NoSuchMethodException {
        Select select = DashboardMapper.class
            .getMethod("selectTeamRanking", LocalDateTime.class, LocalDateTime.class)
            .getAnnotation(Select.class);
        String sql = String.join(" ", select.value()).replaceAll("\\s+", " ");

        assertTrue(sql.contains("a.status IN (6, 7)"));
        assertFalse(sql.contains("a.status IN (8, 9)"));
    }
}
