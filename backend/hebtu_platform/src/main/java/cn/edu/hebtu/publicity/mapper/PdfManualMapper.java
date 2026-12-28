package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.BusPdfManual;
import cn.edu.hebtu.publicity.entity.vo.PdfManualVO;
import cn.edu.hebtu.publicity.service.PdfAccessPolicy;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PdfManualMapper {
   String READ_SCOPE = "  AND (p.status = 1 OR #{scope.administrator} = TRUE\n    OR (#{scope.userId} IS NOT NULL AND (p.uploader_id = #{scope.userId}\n      OR EXISTS (SELECT 1 FROM sys_team readable_team\n        WHERE readable_team.id = p.team_id AND readable_team.status = 1\n          AND #{scope.teacher} = TRUE\n          AND (readable_team.instructor_id = #{scope.userId} OR readable_team.id = #{scope.teamId}))\n      OR EXISTS (SELECT 1 FROM bus_audit_permission readable_audit\n        WHERE readable_audit.user_id = #{scope.userId} AND readable_audit.audit_level = 5))))\n";

   @Select({"SELECT\n    p.id,\n    p.manual_name AS manualName,\n    p.file_url AS fileUrl,\n    p.cover_url AS coverUrl,\n    p.team_id AS teamId,\n    t.team_name AS teamName,\n    p.article_id AS articleId,\n    a.title AS articleTitle,\n    p.sort_order AS sortOrder,\n    p.status,\n    p.reject_reason AS rejectReason,\n    p.uploader_id AS uploaderId,\n    p.view_count AS viewCount,\n    p.like_count AS likeCount,\n    p.comment_count AS commentCount,\n    p.favorite_count AS favoriteCount,\n    p.share_count AS shareCount,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_pdf_manual_like l\n            WHERE l.manual_id = p.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    att.file_size AS fileSize,\n    att.original_name AS originalName,\n    p.gmt_create AS gmtCreate,\n    p.gmt_modified AS gmtModified\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nLEFT JOIN (\n    SELECT biz_id, MAX(file_size) AS file_size, MAX(original_name) AS original_name\n    FROM sys_attachment\n    WHERE biz_type = 'PDF_MANUAL'\n    GROUP BY biz_id\n) att ON att.biz_id = p.id\nWHERE (#{keyword} IS NULL OR p.manual_name LIKE CONCAT('%', #{keyword}, '%')\n    OR t.team_name LIKE CONCAT('%', #{keyword}, '%')\n    OR a.title LIKE CONCAT('%', #{keyword}, '%'))\n  AND p.is_deleted = 0\n  AND (#{teamId} IS NULL OR p.team_id = #{teamId})\n  AND (#{status} IS NULL OR p.status = #{status})\n  AND (p.status = 1 OR #{scope.administrator} = TRUE\n    OR (#{scope.userId} IS NOT NULL AND (p.uploader_id = #{scope.userId}\n      OR EXISTS (SELECT 1 FROM sys_team readable_team\n        WHERE readable_team.id = p.team_id AND readable_team.status = 1\n          AND #{scope.teacher} = TRUE\n          AND (readable_team.instructor_id = #{scope.userId} OR readable_team.id = #{scope.teamId}))\n      OR EXISTS (SELECT 1 FROM bus_audit_permission readable_audit\n        WHERE readable_audit.user_id = #{scope.userId} AND readable_audit.audit_level = 5))))\nORDER BY\n  CASE WHEN #{sort} = 'comments' THEN p.comment_count END DESC,\n  CASE WHEN #{sort} = 'latest' THEN p.gmt_create END DESC,\n  CASE WHEN #{sort} = 'latest' THEN p.id END DESC,\n  p.like_count DESC,\n  p.sort_order DESC,\n  p.gmt_create DESC,\n  p.id DESC\nLIMIT #{offset}, #{pageSize}\n"})
   List<PdfManualVO> selectPage(@Param("scope") PdfAccessPolicy.ReadScope scope, @Param("keyword") String keyword, @Param("teamId") Long teamId, @Param("status") Integer status, @Param("sort") String sort, @Param("currentUserId") Long currentUserId, @Param("offset") int offset, @Param("pageSize") int pageSize);

   @Select({"SELECT COUNT(1)\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nWHERE (#{keyword} IS NULL OR p.manual_name LIKE CONCAT('%', #{keyword}, '%')\n    OR t.team_name LIKE CONCAT('%', #{keyword}, '%')\n    OR a.title LIKE CONCAT('%', #{keyword}, '%'))\n  AND p.is_deleted = 0\n  AND (#{teamId} IS NULL OR p.team_id = #{teamId})\n  AND (#{status} IS NULL OR p.status = #{status})\n  AND (p.status = 1 OR #{scope.administrator} = TRUE\n    OR (#{scope.userId} IS NOT NULL AND (p.uploader_id = #{scope.userId}\n      OR EXISTS (SELECT 1 FROM sys_team readable_team\n        WHERE readable_team.id = p.team_id AND readable_team.status = 1\n          AND #{scope.teacher} = TRUE\n          AND (readable_team.instructor_id = #{scope.userId} OR readable_team.id = #{scope.teamId}))\n      OR EXISTS (SELECT 1 FROM bus_audit_permission readable_audit\n        WHERE readable_audit.user_id = #{scope.userId} AND readable_audit.audit_level = 5))))\n"})
   long countPage(@Param("scope") PdfAccessPolicy.ReadScope scope, @Param("keyword") String keyword, @Param("teamId") Long teamId, @Param("status") Integer status);

   @Select({"SELECT id, manual_name, file_url, cover_url, team_id, article_id,\n       sort_order, status, reject_reason, view_count, like_count, comment_count, favorite_count, share_count,\n       is_deleted, uploader_id, gmt_create, gmt_modified\nFROM bus_pdf_manual\nWHERE id = #{id}\n  AND is_deleted = 0\nLIMIT 1\n"})
   BusPdfManual selectById(@Param("id") Long id);

   @Select({"SELECT id, manual_name, file_url, cover_url, team_id, article_id,\n       sort_order, status, reject_reason, view_count, like_count, comment_count, favorite_count, share_count,\n       is_deleted, uploader_id, gmt_create, gmt_modified\nFROM bus_pdf_manual WHERE id = #{id} AND is_deleted = 0 LIMIT 1 FOR UPDATE\n"})
   BusPdfManual selectByIdForUpdate(@Param("id") Long id);

   @Select({"SELECT\n    p.id,\n    p.manual_name AS manualName,\n    p.file_url AS fileUrl,\n    p.cover_url AS coverUrl,\n    p.team_id AS teamId,\n    t.team_name AS teamName,\n    p.article_id AS articleId,\n    a.title AS articleTitle,\n    p.sort_order AS sortOrder,\n    p.status,\n    p.reject_reason AS rejectReason,\n    p.uploader_id AS uploaderId,\n    p.view_count AS viewCount,\n    p.like_count AS likeCount,\n    p.comment_count AS commentCount,\n    p.favorite_count AS favoriteCount,\n    p.share_count AS shareCount,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_pdf_manual_like l\n            WHERE l.manual_id = p.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    att.file_size AS fileSize,\n    att.original_name AS originalName,\n    p.gmt_create AS gmtCreate,\n    p.gmt_modified AS gmtModified\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nLEFT JOIN (\n    SELECT biz_id, MAX(file_size) AS file_size, MAX(original_name) AS original_name\n    FROM sys_attachment\n    WHERE biz_type = 'PDF_MANUAL'\n    GROUP BY biz_id\n) att ON att.biz_id = p.id\nWHERE p.id = #{id}\n  AND p.is_deleted = 0\nLIMIT 1\n"})
   PdfManualVO selectVoById(@Param("id") Long id, @Param("currentUserId") Long currentUserId);

   @Select({"SELECT\n    p.id,\n    p.manual_name AS manualName,\n    p.file_url AS fileUrl,\n    p.cover_url AS coverUrl,\n    p.team_id AS teamId,\n    t.team_name AS teamName,\n    p.article_id AS articleId,\n    a.title AS articleTitle,\n    p.sort_order AS sortOrder,\n    p.status,\n    p.reject_reason AS rejectReason,\n    p.uploader_id AS uploaderId,\n    p.view_count AS viewCount,\n    p.like_count AS likeCount,\n    p.comment_count AS commentCount,\n    p.favorite_count AS favoriteCount,\n    p.share_count AS shareCount,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_pdf_manual_like l\n            WHERE l.manual_id = p.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    att.file_size AS fileSize,\n    att.original_name AS originalName,\n    p.gmt_create AS gmtCreate,\n    p.gmt_modified AS gmtModified\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nLEFT JOIN (\n    SELECT biz_id, MAX(file_size) AS file_size, MAX(original_name) AS original_name\n    FROM sys_attachment\n    WHERE biz_type = 'PDF_MANUAL'\n    GROUP BY biz_id\n) att ON att.biz_id = p.id\nWHERE p.is_deleted = 0\n  AND p.status = 1\n  AND p.team_id = #{teamId}\n  AND (#{keyword} IS NULL OR p.manual_name LIKE CONCAT('%', #{keyword}, '%')\n      OR t.team_name LIKE CONCAT('%', #{keyword}, '%')\n      OR a.title LIKE CONCAT('%', #{keyword}, '%'))\nORDER BY\n  CASE WHEN #{sort} = 'comments' THEN p.comment_count END DESC,\n  CASE WHEN #{sort} = 'latest' THEN p.gmt_create END DESC,\n  CASE WHEN #{sort} = 'latest' THEN p.id END DESC,\n  p.like_count DESC,\n  p.sort_order DESC,\n  p.gmt_create DESC,\n  p.id DESC\nLIMIT #{offset}, #{pageSize}\n"})
   List<PdfManualVO> selectPublishedByTeam(@Param("teamId") Long teamId, @Param("keyword") String keyword, @Param("sort") String sort, @Param("currentUserId") Long currentUserId, @Param("offset") int offset, @Param("pageSize") int pageSize);

   @Select({"SELECT COUNT(1)\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nWHERE p.is_deleted = 0\n  AND p.status = 1\n  AND p.team_id = #{teamId}\n  AND (#{keyword} IS NULL OR p.manual_name LIKE CONCAT('%', #{keyword}, '%')\n      OR t.team_name LIKE CONCAT('%', #{keyword}, '%')\n      OR a.title LIKE CONCAT('%', #{keyword}, '%'))\n"})
   long countPublishedByTeam(@Param("teamId") Long teamId, @Param("keyword") String keyword);

   @Select({"SELECT\n    p.id,\n    p.manual_name AS manualName,\n    p.file_url AS fileUrl,\n    p.cover_url AS coverUrl,\n    p.team_id AS teamId,\n    t.team_name AS teamName,\n    p.article_id AS articleId,\n    a.title AS articleTitle,\n    p.sort_order AS sortOrder,\n    p.status,\n    p.reject_reason AS rejectReason,\n    p.uploader_id AS uploaderId,\n    p.view_count AS viewCount,\n    p.like_count AS likeCount,\n    p.comment_count AS commentCount,\n    p.favorite_count AS favoriteCount,\n    p.share_count AS shareCount,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_pdf_manual_like l\n            WHERE l.manual_id = p.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    att.file_size AS fileSize,\n    att.original_name AS originalName,\n    p.gmt_create AS gmtCreate,\n    p.gmt_modified AS gmtModified\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nLEFT JOIN (\n    SELECT biz_id, MAX(file_size) AS file_size, MAX(original_name) AS original_name\n    FROM sys_attachment\n    WHERE biz_type = 'PDF_MANUAL'\n    GROUP BY biz_id\n) att ON att.biz_id = p.id\nWHERE p.is_deleted = 0\n  AND p.team_id IS NULL\n  AND (#{keyword} IS NULL OR p.manual_name LIKE CONCAT('%', #{keyword}, '%'))\nORDER BY p.like_count DESC, p.sort_order DESC, p.gmt_create DESC, p.id DESC\nLIMIT #{offset}, #{pageSize}\n"})
   List<PdfManualVO> selectUnbound(@Param("keyword") String keyword, @Param("currentUserId") Long currentUserId, @Param("offset") int offset, @Param("pageSize") int pageSize);

   @Select({"SELECT COUNT(1)\nFROM bus_pdf_manual\nWHERE is_deleted = 0\n  AND team_id IS NULL\n  AND (#{keyword} IS NULL OR manual_name LIKE CONCAT('%', #{keyword}, '%'))\n"})
   long countUnbound(@Param("keyword") String keyword);

   @Select({"SELECT\n    p.id,\n    p.manual_name AS manualName,\n    p.file_url AS fileUrl,\n    p.cover_url AS coverUrl,\n    p.team_id AS teamId,\n    t.team_name AS teamName,\n    p.article_id AS articleId,\n    a.title AS articleTitle,\n    p.sort_order AS sortOrder,\n    p.status,\n    p.reject_reason AS rejectReason,\n    p.uploader_id AS uploaderId,\n    p.view_count AS viewCount,\n    p.like_count AS likeCount,\n    p.comment_count AS commentCount,\n    p.favorite_count AS favoriteCount,\n    p.share_count AS shareCount,\n    CASE\n        WHEN #{currentUserId} IS NULL THEN 0\n        WHEN EXISTS (\n            SELECT 1\n            FROM bus_pdf_manual_like l\n            WHERE l.manual_id = p.id\n              AND l.user_id = #{currentUserId}\n        ) THEN 1\n        ELSE 0\n    END AS liked,\n    att.file_size AS fileSize,\n    att.original_name AS originalName,\n    p.gmt_create AS gmtCreate,\n    p.gmt_modified AS gmtModified\nFROM bus_pdf_manual p\nLEFT JOIN sys_team t ON p.team_id = t.id\nLEFT JOIN bus_article a ON p.article_id = a.id\nLEFT JOIN (\n    SELECT biz_id, MAX(file_size) AS file_size, MAX(original_name) AS original_name\n    FROM sys_attachment\n    WHERE biz_type = 'PDF_MANUAL'\n    GROUP BY biz_id\n) att ON att.biz_id = p.id\nWHERE p.is_deleted = 0\n  AND p.uploader_id = #{uploaderId}\n  AND (#{status} IS NULL OR p.status = #{status})\nORDER BY CASE WHEN p.status = 0 THEN 0 WHEN p.status = 2 THEN 1 ELSE 2 END,\n         p.gmt_create DESC, p.id DESC\nLIMIT #{offset}, #{pageSize}\n"})
   List<PdfManualVO> selectMine(@Param("uploaderId") Long uploaderId, @Param("status") Integer status, @Param("currentUserId") Long currentUserId, @Param("offset") int offset, @Param("pageSize") int pageSize);

   @Select({"SELECT COUNT(1)\nFROM bus_pdf_manual\nWHERE is_deleted = 0\n  AND uploader_id = #{uploaderId}\n  AND (#{status} IS NULL OR status = #{status})\n"})
   long countMine(@Param("uploaderId") Long uploaderId, @Param("status") Integer status);

   @Insert({"INSERT INTO bus_pdf_manual (\n    manual_name, file_url, cover_url, team_id, article_id,\n    sort_order, status, reject_reason, uploader_id\n) VALUES (\n    #{manual.manualName}, #{manual.fileUrl}, #{manual.coverUrl}, #{manual.teamId}, #{manual.articleId},\n    #{manual.sortOrder}, #{manual.status}, #{manual.rejectReason}, #{manual.uploaderId}\n)\n"})
   @Options(
      useGeneratedKeys = true,
      keyProperty = "manual.id"
   )
   int insert(@Param("manual") BusPdfManual manual);

   @Update({"UPDATE bus_pdf_manual\nSET manual_name = #{manual.manualName},\n    file_url = #{manual.fileUrl},\n    cover_url = #{manual.coverUrl},\n    team_id = #{manual.teamId},\n    article_id = #{manual.articleId},\n    sort_order = #{manual.sortOrder},\n    status = #{manual.status},\n    reject_reason = #{manual.rejectReason}\nWHERE id = #{manual.id} AND is_deleted = 0\n"})
   int update(@Param("manual") BusPdfManual manual);

   @Update({"UPDATE bus_pdf_manual\nSET is_deleted = 1\nWHERE id = #{id}\n"})
   int logicDeleteById(@Param("id") Long id);

   @Update({"UPDATE bus_pdf_manual\nSET team_id = #{teamId}\nWHERE id = #{id}\n  AND is_deleted = 0\n"})
   int bindTeam(@Param("id") Long id, @Param("teamId") Long teamId);

   @Select({"SELECT COUNT(1)\nFROM bus_pdf_manual\nWHERE id = #{id}\n  AND status = 1\n  AND is_deleted = 0\n"})
   long countPublishedManual(@Param("id") Long id);

   @Update({"UPDATE bus_pdf_manual\nSET view_count = view_count + 1\nWHERE id = #{id}\n  AND status = 1\n  AND is_deleted = 0\n"})
   int increaseViewCount(@Param("id") Long id);

   @Update({"UPDATE bus_pdf_manual\nSET like_count = like_count + 1\nWHERE id = #{id}\n  AND status = 1\n  AND is_deleted = 0\n"})
   int increaseLikeCount(@Param("id") Long id);

   @Update({"UPDATE bus_pdf_manual\nSET like_count = GREATEST(like_count - 1, 0)\nWHERE id = #{id}\n  AND status = 1\n  AND is_deleted = 0\n"})
   int decreaseLikeCount(@Param("id") Long id);

   @Select({"SELECT COUNT(1)\nFROM bus_pdf_manual_like\nWHERE manual_id = #{manualId}\n  AND user_id = #{userId}\n"})
   long countManualLike(@Param("manualId") Long manualId, @Param("userId") Long userId);

   @Insert({"INSERT INTO bus_pdf_manual_like (manual_id, user_id)\nVALUES (#{manualId}, #{userId})\n"})
   int insertManualLike(@Param("manualId") Long manualId, @Param("userId") Long userId);

   @Delete({"DELETE FROM bus_pdf_manual_like\nWHERE manual_id = #{manualId}\n  AND user_id = #{userId}\n"})
   int deleteManualLike(@Param("manualId") Long manualId, @Param("userId") Long userId);

   @Update({"UPDATE bus_pdf_manual\nSET share_count = share_count + 1\nWHERE id = #{id}\n  AND status = 1\n  AND is_deleted = 0\n"})
   int increaseShareCount(@Param("id") Long id);

   @Update({"UPDATE bus_pdf_manual\nSET comment_count = comment_count + 1\nWHERE id = #{id}\n  AND status = 1\n  AND is_deleted = 0\n"})
   int increaseCommentCount(@Param("id") Long id);

   @Select({"SELECT COUNT(1) FROM bus_pdf_manual WHERE is_deleted = 0"})
   long countAll();

   @Select({"SELECT COUNT(1) FROM bus_pdf_manual WHERE is_deleted = 0 AND status = 1"})
   long countPublished();

   @Select({"SELECT COUNT(1) FROM bus_pdf_manual WHERE is_deleted = 0 AND status = 0"})
   long countDraft();

   @Select({"SELECT COALESCE(SUM(att.file_size), 0)\nFROM sys_attachment att\nJOIN bus_pdf_manual p ON p.id = att.biz_id\nWHERE att.biz_type = 'PDF_MANUAL'\n  AND p.is_deleted = 0\n"})
   long sumFileSize();
}
