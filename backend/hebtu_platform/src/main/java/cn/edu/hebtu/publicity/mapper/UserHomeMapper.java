package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.FeedArticleVO;
import cn.edu.hebtu.publicity.entity.vo.HomeFeaturedTeamVO;
import cn.edu.hebtu.publicity.entity.vo.HomeNoticeVO;
import cn.edu.hebtu.publicity.entity.vo.HomeTeamRankVO;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserHomeMapper {
   @Select({"SELECT COUNT(1) FROM sys_team WHERE status = 1"})
   long countActiveTeams();

   @Select({"SELECT COUNT(1)\nFROM sys_team\nWHERE status = 1\n  AND gmt_create >= #{startTime}\n  AND gmt_create < #{endTime}\n"})
   long countActiveTeamsBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

   @Select({"SELECT COUNT(1) FROM bus_article"})
   long countArticles();

   @Select({"SELECT COUNT(1)\nFROM bus_article\nWHERE gmt_create >= #{startTime}\n  AND gmt_create < #{endTime}\n"})
   long countArticlesBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

   @Select({"SELECT COALESCE(SUM(like_count), 0) FROM bus_article"})
   long sumLikes();

   @Select({"SELECT COALESCE(SUM(like_count), 0)\nFROM bus_article\nWHERE gmt_create >= #{startTime}\n  AND gmt_create < #{endTime}\n"})
   long sumLikesBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

   @Select({"SELECT COUNT(DISTINCT NULLIF(TRIM(school_name), ''))\nFROM sys_team\nWHERE status = 1\n"})
   long countCoveredSchools();

   @Select({"SELECT COUNT(DISTINCT NULLIF(TRIM(school_name), ''))\nFROM sys_team\nWHERE status = 1\n  AND gmt_create >= #{startTime}\n  AND gmt_create < #{endTime}\n"})
   long countCoveredSchoolsBetween(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

   @Select({"SELECT\n    a.id,\n    a.author_id,\n    COALESCE(u.nickname, u.username) AS author_name,\n    u.avatar_url,\n    t.avatar_url AS team_avatar_url,\n    a.team_id,\n    t.team_name,\n    a.category_id,\n    c.category_name,\n    a.title,\n    a.summary,\n    a.content,\n    a.type,\n    a.video_url,\n    a.cover_url,\n    a.external_url,\n    a.status,\n    a.view_count,\n    a.like_count,\n    a.comment_count,\n    a.favorite_count,\n    a.share_count,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_like l\n            WHERE l.article_id = a.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_favorite f\n            WHERE f.article_id = a.id\n              AND f.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS favorited,\n    a.publish_time,\n    a.gmt_create,\n    a.gmt_modified\nFROM bus_article a\nLEFT JOIN sys_user u ON a.author_id = u.id\nLEFT JOIN sys_team t ON a.team_id = t.id\nLEFT JOIN bus_category c ON a.category_id = c.id\n  WHERE a.status = 7\n  AND a.gmt_create >= #{startTime}\nORDER BY a.gmt_create DESC, a.id DESC\nLIMIT #{limit}\n"})
   List<FeedArticleVO> selectLatestPosts(@Param("startTime") LocalDateTime startTime, @Param("currentUserId") Long currentUserId, @Param("limit") Integer limit);

   @Select({"SELECT a.title\nFROM bus_article a\n  WHERE a.status = 7\n  AND a.gmt_create >= #{startTime}\nORDER BY a.like_count DESC, a.gmt_create DESC, a.id DESC\nLIMIT #{limit}\n"})
   List<String> selectHotArticleTitles(@Param("startTime") LocalDateTime startTime, @Param("limit") Integer limit);

   @Select({"SELECT\n    a.id,\n    a.author_id,\n    COALESCE(u.nickname, u.username) AS author_name,\n    u.avatar_url,\n    t.avatar_url AS team_avatar_url,\n    a.team_id,\n    t.team_name,\n    a.category_id,\n    c.category_name,\n    a.title,\n    a.summary,\n    a.content,\n    a.type,\n    a.video_url,\n    a.cover_url,\n    a.external_url,\n    a.status,\n    a.view_count,\n    a.like_count,\n    a.comment_count,\n    a.favorite_count,\n    a.share_count,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_like l\n            WHERE l.article_id = a.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_favorite f\n            WHERE f.article_id = a.id\n              AND f.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS favorited,\n    a.publish_time,\n    a.gmt_create,\n    a.gmt_modified\nFROM bus_article a\nLEFT JOIN sys_user u ON a.author_id = u.id\nLEFT JOIN sys_team t ON a.team_id = t.id\nLEFT JOIN bus_category c ON a.category_id = c.id\n  WHERE a.status = 7\n  AND a.gmt_create >= #{startTime}\nORDER BY a.like_count DESC, a.gmt_create DESC, a.id DESC\nLIMIT #{limit}\n"})
   List<FeedArticleVO> selectHotPosts(@Param("startTime") LocalDateTime startTime, @Param("currentUserId") Long currentUserId, @Param("limit") Integer limit);

   @Select({"SELECT\n    a.id,\n    a.title,\n    DATE_FORMAT(a.publish_time, '%m-%d') AS date,\n    a.content,\n    'announcement' AS bizType,\n    a.id AS bizId\nFROM sys_platform_announcement a\nWHERE a.status = 1\nORDER BY a.publish_time DESC, a.id DESC\nLIMIT #{limit}\n"})
   List<HomeNoticeVO> selectHomeNotices(@Param("limit") Integer limit);

   @Select({"SELECT\n    t.id,\n    t.team_name AS name,\n    CASE\n        WHEN NULLIF(TRIM(t.region), '') IS NOT NULL\n         AND NULLIF(TRIM(t.school_name), '') IS NOT NULL\n            THEN CONCAT(t.region, ' · ', t.school_name)\n        WHEN NULLIF(TRIM(t.region), '') IS NOT NULL THEN t.region\n        WHEN NULLIF(TRIM(t.school_name), '') IS NOT NULL THEN t.school_name\n        ELSE '未设置地区'\n    END AS region,\n    CASE\n        WHEN MIN(a.gmt_create) IS NULL THEN CONCAT(DATE_FORMAT(t.gmt_create, '%Y.%m'), '-至今')\n        WHEN DATE_FORMAT(MIN(a.gmt_create), '%Y.%m') = DATE_FORMAT(MAX(a.gmt_create), '%Y.%m')\n            THEN DATE_FORMAT(MIN(a.gmt_create), '%Y.%m')\n        ELSE CONCAT(DATE_FORMAT(MIN(a.gmt_create), '%Y.%m'), '-', DATE_FORMAT(MAX(a.gmt_create), '%Y.%m'))\n    END AS period,\n    t.intro AS description,\n    COALESCE(NULLIF(t.featured_image_url, ''), NULLIF(t.avatar_url, ''), NULLIF(t.cover_url, ''), NULLIF(t.banner_url, '')) AS imageUrl,\n    COUNT(a.id) AS articleCount,\n    COALESCE(SUM(a.like_count), 0) AS likeCount\nFROM sys_team t\nLEFT JOIN bus_article a ON a.team_id = t.id\n    AND a.status IN (6, 7)\nWHERE t.status = 1 AND t.is_featured = 1\nGROUP BY t.id, t.team_name, t.region, t.school_name, t.gmt_create,\n         t.intro, t.avatar_url, t.cover_url, t.banner_url, t.featured_image_url, t.sort_order\nORDER BY t.sort_order ASC, articleCount DESC, likeCount DESC, t.id ASC\nLIMIT #{limit}\n"})
   List<HomeFeaturedTeamVO> selectFeaturedTeams(@Param("limit") Integer limit);

   @Select({"SELECT\n    t.id AS teamId,\n    t.team_name AS teamName,\n    t.region,\n    t.school_name AS schoolName,\n    COALESCE(NULLIF(t.avatar_url, ''), NULLIF(t.cover_url, ''), NULLIF(t.banner_url, '')) AS avatarUrl,\n    COUNT(a.id) AS articleCount,\n    COALESCE(SUM(CASE WHEN a.status IN (6, 7) THEN 1 ELSE 0 END), 0) AS approvedCount,\n    COALESCE(SUM(a.like_count), 0) AS likeCount,\n    COALESCE(SUM(a.comment_count), 0) AS commentCount,\n    COALESCE(SUM(a.share_count), 0) AS shareCount\nFROM sys_team t\nLEFT JOIN bus_article a ON a.team_id = t.id\n    AND (#{startTime} IS NULL OR a.gmt_create >= #{startTime})\nWHERE t.status = 1\nGROUP BY t.id, t.team_name, t.region, t.school_name,\n         t.avatar_url, t.cover_url, t.banner_url\nORDER BY articleCount DESC, approvedCount DESC, likeCount DESC, t.id ASC\n"})
   List<HomeTeamRankVO> selectTeamRanking(@Param("startTime") LocalDateTime startTime);
}
