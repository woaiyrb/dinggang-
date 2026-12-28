package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.dto.AuditArticleEditRequest;
import cn.edu.hebtu.publicity.entity.pojo.ArticleAsset;
import cn.edu.hebtu.publicity.entity.vo.ArticleAssetVO;
import cn.edu.hebtu.publicity.entity.vo.ArticleVO;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 投稿稿件数据访问。
 */
@Mapper
public interface ArticleMapper {

    @Insert("""
        INSERT INTO bus_article (
            author_id, team_id, category_id, title, summary, content,
            type, video_url, cover_url, video_duration_seconds, status
        ) VALUES (
            #{article.authorId}, #{article.teamId}, #{article.categoryId},
            #{article.title}, #{article.summary}, #{article.content},
            #{article.type}, #{article.videoUrl}, #{article.coverUrl},
            #{article.videoDurationSeconds}, #{article.status}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "article.id")
    int insert(@Param("article") Article article);

    @Insert("""
        INSERT INTO bus_article (
            id, author_id, team_id, category_id, title, summary, content,
            type, video_url, cover_url, video_duration_seconds, status
        ) VALUES (
            #{article.id}, #{article.authorId}, #{article.teamId}, #{article.categoryId},
            #{article.title}, #{article.summary}, #{article.content},
            #{article.type}, #{article.videoUrl}, #{article.coverUrl},
            #{article.videoDurationSeconds}, #{article.status}
        )
        """)
    int insertWithId(@Param("article") Article article);

    @Update("""
        UPDATE bus_article
        SET team_id = #{article.teamId},
            category_id = #{article.categoryId},
            title = #{article.title},
            summary = #{article.summary},
            content = #{article.content},
            type = #{article.type},
            video_url = #{article.videoUrl},
            cover_url = #{article.coverUrl},
            video_duration_seconds = #{article.videoDurationSeconds},
            status = #{article.status}
        WHERE id = #{article.id}
          AND author_id = #{article.authorId}
          AND status IN (0, 8, 9)
        """)
    int updateDraft(@Param("article") Article article);

    @Update("""
        UPDATE bus_article SET team_id = #{teamId}
        WHERE id = #{articleId} AND author_id = #{authorId} AND status IN (0, 8, 9)
        """)
    int updateSubmissionTeam(@Param("articleId") Long articleId, @Param("authorId") Long authorId,
        @Param("teamId") Long teamId);

    /**
     * 审核过程中修改稿件正文信息，不改变作者、分队和当前审核状态。
     */
    @Update("""
        UPDATE bus_article
        SET title = COALESCE(#{edit.title}, title),
            summary = COALESCE(#{edit.summary}, summary),
            content = COALESCE(#{edit.content}, content),
            category_id = COALESCE(#{edit.categoryId}, category_id),
            type = COALESCE(#{edit.type}, type),
            video_url = COALESCE(#{edit.videoUrl}, video_url),
            cover_url = COALESCE(#{edit.coverUrl}, cover_url),
            video_duration_seconds = COALESCE(#{edit.videoDurationSeconds}, video_duration_seconds)
        WHERE id = #{articleId}
          AND status = #{expectedStatus}
        """)
    int updateDuringAudit(
        @Param("articleId") Long articleId,
        @Param("expectedStatus") Integer expectedStatus,
        @Param("edit") AuditArticleEditRequest edit
    );

    @Update("""
        UPDATE bus_article
        SET status = #{status},
            submitted_time = CASE WHEN #{status} IN (1, 10) THEN CURRENT_TIMESTAMP ELSE submitted_time END
        WHERE id = #{articleId}
          AND author_id = #{authorId}
        """)
    int updateStatus(
        @Param("articleId") Long articleId,
        @Param("authorId") Long authorId,
        @Param("status") Integer status
    );

    @Update("""
        UPDATE bus_article
        SET status = #{status},
            submitted_time = CASE WHEN #{status} IN (1, 10) THEN CURRENT_TIMESTAMP ELSE submitted_time END
        WHERE id = #{articleId}
        """)
    int updateStatusById(@Param("articleId") Long articleId, @Param("status") Integer status);

    @Update("""
        UPDATE bus_article
        SET content = #{content},
            title = CASE WHEN #{title} IS NULL OR #{title} = '' THEN title ELSE #{title} END,
            cover_url = CASE WHEN #{coverUrl} IS NULL OR #{coverUrl} = '' THEN cover_url ELSE #{coverUrl} END
        WHERE id = #{articleId}
        """)
    int updateContentFromXiumi(
        @Param("articleId") Long articleId,
        @Param("title") String title,
        @Param("content") String content,
        @Param("coverUrl") String coverUrl
    );

    @Update("""
        UPDATE bus_article
        SET view_count = #{viewCount},
            share_count = #{shareCount}
        WHERE id = #{articleId}
        """)
    int updateStats(
        @Param("articleId") Long articleId,
        @Param("viewCount") Integer viewCount,
        @Param("shareCount") Integer shareCount
    );

    @Select("""
        SELECT COUNT(1)
        FROM bus_article
        WHERE category_id = #{categoryId}
        """)
    int countByCategoryId(@Param("categoryId") Long categoryId);

    @Select("""
        SELECT *
        FROM bus_article
        WHERE title = #{title}
          AND external_url IS NOT NULL
        ORDER BY id DESC
        LIMIT 1
        """)
    Article selectOneByTitleWithExternalUrl(@Param("title") String title);

    @Select("""
        SELECT id, author_id, team_id, category_id, title, summary, content,
               type, video_url, cover_url, external_url, video_duration_seconds, status,
               view_count, like_count, comment_count, favorite_count, share_count, is_pinned,
               submitted_time, publish_time, gmt_create, gmt_modified
        FROM bus_article
        WHERE id = #{id}
        LIMIT 1
        """)
    Article selectById(@Param("id") Long id);

    @Select("""
        SELECT id, author_id, team_id, category_id, title, content, status
        FROM bus_article
        WHERE status = 10
          AND gmt_modified < #{cutoff}
        ORDER BY id ASC
        """)
    List<Article> selectAiReviewingBefore(@Param("cutoff") LocalDateTime cutoff);

    @Select("""
        SELECT id, author_id, team_id, category_id, title, summary, content,
               type, video_url, cover_url, external_url, video_duration_seconds, status,
               view_count, like_count, comment_count, favorite_count, share_count, is_pinned,
               submitted_time, publish_time, gmt_create, gmt_modified
        FROM bus_article
        WHERE id = #{id}
          AND author_id = #{authorId}
        LIMIT 1
        """)
    Article selectMineById(@Param("id") Long id, @Param("authorId") Long authorId);

    @Select("""
        SELECT
            a.id,
            a.author_id AS authorId,
            COALESCE(u.nickname, u.username) AS authorName,
            u.avatar_url AS avatarUrl,
            a.team_id AS teamId,
            t.team_name AS teamName,
            t.avatar_url AS teamAvatarUrl,
            a.category_id AS categoryId,
            c.category_name AS categoryName,
            c.writing_tips AS writingTip,
            a.title,
            a.summary,
            a.content,
            a.type,
            a.video_url AS videoUrl,
            a.cover_url AS coverUrl,
            a.external_url AS externalUrl,
            a.video_duration_seconds AS videoDurationSeconds,
            a.status,
            a.view_count AS viewCount,
            a.like_count AS likeCount,
            a.comment_count AS commentCount,
            a.favorite_count AS favoriteCount,
            a.share_count AS shareCount,
            a.is_pinned AS isPinned,
            CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_like l
                    WHERE l.article_id = a.id
                      AND l.user_id = #{authorId}
                ) THEN 1
                ELSE 0
            END AS liked,
            CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_favorite f
                    WHERE f.article_id = a.id
                      AND f.user_id = #{authorId}
                ) THEN 1
                ELSE 0
            END AS favorited,
            a.submitted_time AS submittedTime,
            a.publish_time AS publishTime,
            a.gmt_create AS gmtCreate,
            a.gmt_modified AS gmtModified
        FROM bus_article a
        LEFT JOIN sys_user u ON a.author_id = u.id
        LEFT JOIN sys_team t ON a.team_id = t.id
        LEFT JOIN bus_category c ON a.category_id = c.id
        WHERE a.id = #{id}
          AND a.author_id = #{authorId}
        LIMIT 1
        """)
    ArticleVO selectMineVoById(@Param("id") Long id, @Param("authorId") Long authorId);

    @Select("""
        SELECT
            a.id,
            a.author_id AS authorId,
            COALESCE(u.nickname, u.username) AS authorName,
            u.avatar_url AS avatarUrl,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            a.team_id AS teamId,
            t.team_name AS teamName,
            t.avatar_url AS teamAvatarUrl,
            a.category_id AS categoryId,
            c.category_name AS categoryName,
            c.writing_tips AS writingTip,
            a.title,
            a.summary,
            a.content,
            a.type,
            a.video_url AS videoUrl,
            a.cover_url AS coverUrl,
            a.external_url AS externalUrl,
            a.video_duration_seconds AS videoDurationSeconds,
            a.status,
            a.view_count AS viewCount,
            a.like_count AS likeCount,
            a.comment_count AS commentCount,
            a.favorite_count AS favoriteCount,
            a.share_count AS shareCount,
            a.is_pinned AS isPinned,
            CASE
                WHEN #{currentUserId} IS NULL THEN 0
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_like l
                    WHERE l.article_id = a.id
                      AND l.user_id = #{currentUserId}
                ) THEN 1
                ELSE 0
            END AS liked,
            CASE
                WHEN #{currentUserId} IS NULL THEN 0
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_favorite f
                    WHERE f.article_id = a.id
                      AND f.user_id = #{currentUserId}
                ) THEN 1
                ELSE 0
            END AS favorited,
            a.submitted_time AS submittedTime,
            a.publish_time AS publishTime,
            a.gmt_create AS gmtCreate,
            a.gmt_modified AS gmtModified
        FROM bus_article a
        LEFT JOIN sys_user u ON a.author_id = u.id
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON a.team_id = t.id
        LEFT JOIN bus_category c ON a.category_id = c.id
        WHERE a.id = #{id}
          AND a.status = 7
        LIMIT 1
        """)
    ArticleVO selectVisibleVoById(@Param("id") Long id, @Param("currentUserId") Long currentUserId);

    @Select("""
        <script>
        SELECT
            a.id,
            a.author_id AS authorId,
            COALESCE(u.nickname, u.username) AS authorName,
            u.avatar_url AS avatarUrl,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            a.team_id AS teamId,
            t.team_name AS teamName,
            t.avatar_url AS teamAvatarUrl,
            a.category_id AS categoryId,
            c.category_name AS categoryName,
            c.writing_tips AS writingTip,
            a.title,
            a.summary,
            a.content,
            a.type,
            a.video_url AS videoUrl,
            a.cover_url AS coverUrl,
            a.external_url AS externalUrl,
            a.video_duration_seconds AS videoDurationSeconds,
            a.status,
            a.view_count AS viewCount,
            a.like_count AS likeCount,
            a.comment_count AS commentCount,
            a.favorite_count AS favoriteCount,
            a.share_count AS shareCount,
            a.is_pinned AS isPinned,
            CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_like l
                    WHERE l.article_id = a.id
                      AND l.user_id = #{authorId}
                ) THEN 1
                ELSE 0
            END AS liked,
            CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_favorite f
                    WHERE f.article_id = a.id
                      AND f.user_id = #{authorId}
                ) THEN 1
                ELSE 0
            END AS favorited,
            a.submitted_time AS submittedTime,
            a.publish_time AS publishTime,
            a.gmt_create AS gmtCreate,
            a.gmt_modified AS gmtModified
        FROM bus_article a
        LEFT JOIN sys_user u ON a.author_id = u.id
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON a.team_id = t.id
        LEFT JOIN bus_category c ON a.category_id = c.id
        WHERE a.author_id = #{authorId}
          <if test="status != null">
              <choose>
                <when test="status == -1">
                 AND (a.status BETWEEN 1 AND 5 OR a.status = 10)
                </when>
                <otherwise>
                  AND a.status = #{status}
              </otherwise>
            </choose>
          </if>
          <if test="keyword != null and keyword != ''">
            AND (a.title LIKE CONCAT('%', #{keyword}, '%') OR a.summary LIKE CONCAT('%', #{keyword}, '%'))
          </if>
          <if test="categoryId != null and categoryId > 0">
            AND a.category_id = #{categoryId}
          </if>
          <if test="startDate != null and startDate != ''">
            AND DATE(a.gmt_create) &gt;= #{startDate}
          </if>
          <if test="endDate != null and endDate != ''">
            AND DATE(a.gmt_create) &lt;= #{endDate}
          </if>
        ORDER BY a.is_pinned DESC, a.gmt_modified DESC, a.id DESC
        LIMIT #{offset}, #{pageSize}
        </script>
        """)
    List<ArticleVO> selectMinePage(
        @Param("authorId") Long authorId,
        @Param("status") Integer status,
        @Param("keyword") String keyword,
        @Param("categoryId") Long categoryId,
        @Param("startDate") String startDate,
        @Param("endDate") String endDate,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        <script>
        SELECT COUNT(1)
        FROM bus_article a
        WHERE a.author_id = #{authorId}
          <if test="status != null">
              <choose>
                <when test="status == -1">
                 AND (a.status BETWEEN 1 AND 5 OR a.status = 10)
                </when>
                <otherwise>
                  AND a.status = #{status}
              </otherwise>
            </choose>
          </if>
          <if test="keyword != null and keyword != ''">
            AND (a.title LIKE CONCAT('%', #{keyword}, '%') OR a.summary LIKE CONCAT('%', #{keyword}, '%'))
          </if>
          <if test="categoryId != null and categoryId > 0">
            AND a.category_id = #{categoryId}
          </if>
          <if test="startDate != null and startDate != ''">
            AND DATE(a.gmt_create) &gt;= #{startDate}
          </if>
          <if test="endDate != null and endDate != ''">
            AND DATE(a.gmt_create) &lt;= #{endDate}
          </if>
        </script>
        """)
    long countMinePage(
        @Param("authorId") Long authorId,
        @Param("status") Integer status,
        @Param("keyword") String keyword,
        @Param("categoryId") Long categoryId,
        @Param("startDate") String startDate,
        @Param("endDate") String endDate
    );

    @Select("""
        SELECT
            a.id,
            a.author_id AS authorId,
            COALESCE(u.nickname, u.username) AS authorName,
            u.avatar_url AS avatarUrl,
            a.team_id AS teamId,
            t.team_name AS teamName,
            t.avatar_url AS teamAvatarUrl,
            a.category_id AS categoryId,
            c.category_name AS categoryName,
            c.writing_tips AS writingTip,
            a.title,
            a.summary,
            a.content,
            a.type,
            a.video_url AS videoUrl,
            a.cover_url AS coverUrl,
            a.external_url AS externalUrl,
            a.video_duration_seconds AS videoDurationSeconds,
            a.status,
            a.view_count AS viewCount,
            a.like_count AS likeCount,
            a.comment_count AS commentCount,
            a.favorite_count AS favoriteCount,
            a.share_count AS shareCount,
            a.is_pinned AS isPinned,
            CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_like l
                    WHERE l.article_id = a.id
                      AND l.user_id = #{authorId}
                ) THEN 1
                ELSE 0
            END AS liked,
            CASE
                WHEN EXISTS (
                    SELECT 1
                    FROM bus_favorite f
                    WHERE f.article_id = a.id
                      AND f.user_id = #{authorId}
                ) THEN 1
                ELSE 0
            END AS favorited,
            a.submitted_time AS submittedTime,
            a.publish_time AS publishTime,
            a.gmt_create AS gmtCreate,
            a.gmt_modified AS gmtModified
        FROM bus_article a
        LEFT JOIN sys_user u ON a.author_id = u.id
        LEFT JOIN sys_team t ON a.team_id = t.id
        LEFT JOIN bus_category c ON a.category_id = c.id
        WHERE a.author_id = #{authorId}
          AND a.status = 0
        ORDER BY a.is_pinned DESC, a.gmt_modified DESC, a.id DESC
        LIMIT #{offset}, #{pageSize}
        """)
    List<ArticleVO> selectDraftPage(
        @Param("authorId") Long authorId,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        SELECT COUNT(1)
        FROM bus_article
        WHERE author_id = #{authorId}
          AND status = 0
        """)
    long countDraftPage(@Param("authorId") Long authorId);

    @Delete("""
        DELETE FROM bus_article
        WHERE id = #{articleId}
          AND author_id = #{authorId}
          AND status = 0
        """)
    int deleteDraft(@Param("articleId") Long articleId, @Param("authorId") Long authorId);

    @Delete("""
        DELETE FROM bus_article
        WHERE id = #{articleId}
          AND author_id = #{authorId}
          AND (status IN (0, 8, 9) OR status BETWEEN 1 AND 5)
        """)
    int deleteMineArticle(@Param("articleId") Long articleId, @Param("authorId") Long authorId);

    @Delete("""
        DELETE FROM bus_article
        WHERE id = #{articleId}
        """)
    int deleteById(@Param("articleId") Long articleId);

    @Update("""
        UPDATE bus_article
        SET is_pinned = #{pinned}
        WHERE id = #{articleId}
          AND author_id = #{authorId}
        """)
    int updatePinned(
        @Param("articleId") Long articleId,
        @Param("authorId") Long authorId,
        @Param("pinned") Boolean pinned
    );

    @Insert("""
        INSERT INTO drafts (article_id, author_id, last_snapshot)
        VALUES (#{articleId}, #{authorId}, #{snapshot})
        ON DUPLICATE KEY UPDATE
            last_snapshot = VALUES(last_snapshot),
            gmt_modified = CURRENT_TIMESTAMP
        """)
    int upsertDraft(
        @Param("articleId") Long articleId,
        @Param("authorId") Long authorId,
        @Param("snapshot") String snapshot
    );

    @Delete("""
        DELETE FROM drafts
        WHERE article_id = #{articleId}
        """)
    int deleteDraftRecord(@Param("articleId") Long articleId);

    @Delete("""
        DELETE FROM article_assets
        WHERE article_id = #{articleId}
        """)
    int deleteAssets(@Param("articleId") Long articleId);

    @Insert("""
        INSERT INTO article_assets (
            article_id, asset_type, url, file_name, file_size, duration_seconds, sort_no
        ) VALUES (
            #{asset.articleId}, #{asset.assetType}, #{asset.url}, #{asset.fileName},
            #{asset.fileSize}, #{asset.durationSeconds}, #{asset.sortNo}
        )
        """)
    int insertAsset(@Param("asset") ArticleAsset asset);

    @Select("""
        SELECT id, article_id AS articleId, asset_type AS assetType, url,
               file_name AS fileName, file_size AS fileSize,
               duration_seconds AS durationSeconds, sort_no AS sortNo, gmt_create AS gmtCreate
        FROM article_assets
        WHERE article_id = #{articleId}
        ORDER BY sort_no ASC, id ASC
        """)
    List<ArticleAssetVO> selectAssets(@Param("articleId") Long articleId);

    @Select("""
        <script>
        SELECT
            a.id,
            a.author_id AS authorId,
            COALESCE(u.nickname, u.username) AS authorName,
            u.avatar_url AS avatarUrl,
            a.team_id AS teamId,
            t.team_name AS teamName,
            t.avatar_url AS teamAvatarUrl,
            a.category_id AS categoryId,
            c.category_name AS categoryName,
            c.writing_tips AS writingTip,
            a.title,
            a.summary,
            a.content,
            a.type,
            a.video_url AS videoUrl,
            a.cover_url AS coverUrl,
            a.external_url AS externalUrl,
            a.video_duration_seconds AS videoDurationSeconds,
            a.status,
            a.view_count AS viewCount,
            a.like_count AS likeCount,
            a.comment_count AS commentCount,
            a.favorite_count AS favoriteCount,
            a.share_count AS shareCount,
            a.is_pinned AS isPinned,
            0 AS liked,
            0 AS favorited,
            a.submitted_time AS submittedTime,
            a.publish_time AS publishTime,
            a.gmt_create AS gmtCreate,
            a.gmt_modified AS gmtModified
        FROM bus_article a
        LEFT JOIN sys_user u ON a.author_id = u.id
        LEFT JOIN sys_team t ON a.team_id = t.id
        LEFT JOIN bus_category c ON a.category_id = c.id
        <where>
          <if test="perms != null and perms.size() > 0">
            AND (
              <foreach collection="perms" item="p" separator=" OR ">
                (a.status = #{p.auditLevel} <if test="p.targetTeamId != null"> AND a.team_id = #{p.targetTeamId} </if>)
              </foreach>
            )
          </if>
          <if test="status != null">
            AND a.status = #{status}
          </if>
          <if test="requestedTeamId != null">
            AND a.team_id = #{requestedTeamId}
          </if>
        </where>
        ORDER BY a.gmt_modified DESC
        LIMIT #{offset}, #{pageSize}
        </script>
        """)
    List<ArticleVO> selectAuditTodos(
        @Param("perms") List<cn.edu.hebtu.publicity.entity.AuditPermission> perms,
        @Param("status") Integer status,
        @Param("requestedTeamId") Long requestedTeamId,
        @Param("categoryId") Long categoryId,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        <script>
        SELECT COUNT(1)
        FROM bus_article a
        <where>
          <if test="perms != null and perms.size() > 0">
            AND (
              <foreach collection="perms" item="p" separator=" OR ">
                (a.status = #{p.auditLevel} <if test="p.targetTeamId != null"> AND a.team_id = #{p.targetTeamId} </if>)
              </foreach>
            )
          </if>
          <if test="status != null">
            AND a.status = #{status}
          </if>
          <if test="requestedTeamId != null">
            AND a.team_id = #{requestedTeamId}
          </if>
        </where>
        </script>
        """)
    long countAuditTodos(
        @Param("perms") List<cn.edu.hebtu.publicity.entity.AuditPermission> perms,
        @Param("status") Integer status,
        @Param("requestedTeamId") Long requestedTeamId,
        @Param("categoryId") Long categoryId
    );
}
