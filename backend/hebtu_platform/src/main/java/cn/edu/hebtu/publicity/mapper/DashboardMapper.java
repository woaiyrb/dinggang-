package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.ArticleRankItem;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.StatusItem;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.TeamRankItem;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.TrendItem;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DashboardMapper {

    @Select("""
        SELECT COUNT(1)
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long countArticles(@Param("startTime") LocalDateTime startTime,
                       @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COUNT(1) FROM sys_team WHERE status = 1")
    long countTeams();

    @Select("""
        SELECT COUNT(DISTINCT NULLIF(TRIM(school_name), ''))
        FROM sys_team
        WHERE status = 1
        """)
    long countCoveredSchools();

    @Select("SELECT COUNT(1) FROM sys_user WHERE status = 1")
    long countUsers();

    @Select("""
        SELECT COUNT(1)
        FROM bus_pdf_manual
        WHERE is_deleted = 0
          AND gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long countPdfs(@Param("startTime") LocalDateTime startTime,
                   @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COALESCE(SUM(view_count), 0)
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long sumViews(@Param("startTime") LocalDateTime startTime,
                  @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COALESCE(SUM(like_count), 0)
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long sumLikes(@Param("startTime") LocalDateTime startTime,
                  @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COALESCE(SUM(comment_count), 0)
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long sumComments(@Param("startTime") LocalDateTime startTime,
                     @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COALESCE(SUM(favorite_count), 0)
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long sumFavorites(@Param("startTime") LocalDateTime startTime,
                      @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COALESCE(SUM(share_count), 0)
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long sumShares(@Param("startTime") LocalDateTime startTime,
                   @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COUNT(1)
        FROM bus_article
          WHERE status = 7
          AND gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        """)
    long countPassedArticles(@Param("startTime") LocalDateTime startTime,
                             @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT DATE_FORMAT(gmt_create, '%m-%d') AS label, COUNT(1) AS value
        FROM bus_article
        WHERE gmt_create >= #{startTime}
          AND gmt_create < #{endTime}
        GROUP BY DATE_FORMAT(gmt_create, '%m-%d')
        ORDER BY MIN(gmt_create)
        """)
    List<TrendItem> selectArticleTrend(@Param("startTime") LocalDateTime startTime,
                                       @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT grouped.status,
               grouped.label,
               SUM(grouped.value) AS value
        FROM (
            SELECT CASE
                       WHEN status IN (6, 7) THEN 6
                       WHEN status IN (8, 9) THEN 8
                       WHEN status BETWEEN 1 AND 5 THEN 1
                   END AS status,
                   CASE
                       WHEN status IN (6, 7) THEN '已通过'
                       WHEN status IN (8, 9) THEN '未通过'
                       WHEN status BETWEEN 1 AND 5 THEN '待审核'
                   END AS label,
                   COUNT(1) AS value
            FROM bus_article
            WHERE gmt_create >= #{startTime}
              AND gmt_create < #{endTime}
              AND status BETWEEN 1 AND 9
            GROUP BY CASE
                         WHEN status IN (6, 7) THEN 6
                         WHEN status IN (8, 9) THEN 8
                         WHEN status BETWEEN 1 AND 5 THEN 1
                     END,
                     CASE
                         WHEN status IN (6, 7) THEN '已通过'
                         WHEN status IN (8, 9) THEN '未通过'
                         WHEN status BETWEEN 1 AND 5 THEN '待审核'
                     END
        ) grouped
        GROUP BY grouped.status, grouped.label
        ORDER BY FIELD(grouped.status, 6, 8, 1)
        """)
    List<StatusItem> selectStatusDistribution(@Param("startTime") LocalDateTime startTime,
                                              @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT t.id AS teamId,
               t.team_name AS teamName,
               t.region,
               t.school_name AS schoolName,
               COUNT(a.id) AS articleCount,
               COALESCE(SUM(CASE WHEN a.status IN (6, 7) THEN 1 ELSE 0 END), 0) AS approvedCount,
               COALESCE(SUM(CASE WHEN a.status = 7 THEN 1 ELSE 0 END), 0) AS publishedCount,
               COALESCE(SUM(a.view_count), 0) AS viewCount,
               COALESCE(SUM(a.like_count), 0) AS likeCount,
               COALESCE(SUM(a.comment_count), 0) AS commentCount,
               COALESCE(SUM(a.share_count), 0) AS shareCount
        FROM sys_team t
        LEFT JOIN bus_article a ON a.team_id = t.id
            AND a.gmt_create >= #{startTime}
            AND a.gmt_create < #{endTime}
        WHERE t.status = 1
        GROUP BY t.id, t.team_name, t.region, t.school_name
        ORDER BY articleCount DESC, approvedCount DESC, likeCount DESC, t.id ASC
        """)
    List<TeamRankItem> selectTeamRanking(@Param("startTime") LocalDateTime startTime,
                                         @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT a.id AS articleId,
               a.title,
               a.team_id AS teamId,
               t.team_name AS teamName,
               a.view_count AS viewCount,
               (a.like_count + a.comment_count + a.favorite_count + a.share_count) AS interactionCount
        FROM bus_article a
        LEFT JOIN sys_team t ON a.team_id = t.id
        WHERE a.gmt_create >= #{startTime}
          AND a.gmt_create < #{endTime}
        ORDER BY a.view_count DESC, interactionCount DESC, a.id DESC
        LIMIT 100
        """)
    List<ArticleRankItem> selectHotArticles(@Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime);
}
