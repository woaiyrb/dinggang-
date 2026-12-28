package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.FeedArticleVO;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 实习动态数据查询。
 */
@Mapper
public interface FeedMapper {

    /**
     * 分页查询已发布稿件动态。
     */
    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                u.avatar_url,
                a.team_id,
                t.team_name,
                t.avatar_url AS team_avatar_url,
                a.category_id,
                c.category_name,
                a.title,
                a.summary,
                a.content,
                a.type,
                a.video_url,
                a.cover_url,
                a.external_url,
                a.status,
                a.view_count,
                a.like_count,
                a.comment_count,
                a.favorite_count,
                a.share_count,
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
                a.publish_time,
                a.gmt_create,
                a.gmt_modified
            FROM bus_article a
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            WHERE a.status = 7
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
              AND (#{authorId} IS NULL OR a.author_id = #{authorId})
              AND (#{categoryId} IS NULL OR a.category_id = #{categoryId})
              AND (#{startTime} IS NULL OR COALESCE(a.publish_time, a.gmt_create) >= #{startTime})
            ORDER BY
                CASE
                    WHEN #{sort} = 'likes'
                    THEN a.like_count
                    ELSE NULL
                END DESC,
                CASE
                    WHEN #{sort} = 'likes'
                    THEN a.comment_count
                    ELSE NULL
                END DESC,
                a.publish_time DESC,
                a.gmt_create DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<FeedArticleVO> selectPage(@Param("teamId") Long teamId,
                                   @Param("authorId") Long authorId,
                                   @Param("categoryId") Long categoryId,
                                   @Param("startTime") LocalDateTime startTime,
                                   @Param("currentUserId") Long currentUserId,
                                   @Param("sort") String sort,
                                   @Param("offset") Integer offset,
                                   @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                u.avatar_url,
                a.team_id,
                t.team_name,
                t.avatar_url AS team_avatar_url,
                a.category_id,
                c.category_name,
                a.title,
                a.summary,
                a.content,
                a.type,
                a.video_url,
                a.cover_url,
                a.external_url,
                a.status,
                a.view_count,
                a.like_count,
                a.comment_count,
                a.favorite_count,
                a.share_count,
                CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM bus_like l
                        WHERE l.article_id = a.id
                          AND l.user_id = #{currentUserId}
                    ) THEN 1
                    ELSE 0
                END AS liked,
                1 AS favorited,
                a.publish_time,
                a.gmt_create,
                a.gmt_modified,
                f.gmt_create AS actionTime
            FROM bus_favorite f
            INNER JOIN bus_article a ON f.article_id = a.id
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            WHERE f.user_id = #{currentUserId}
              AND a.status = 7
            ORDER BY
                CASE WHEN #{sort} = 'views' THEN a.view_count END DESC,
                CASE WHEN #{sort} = 'likes' THEN a.like_count END DESC,
                CASE WHEN #{sort} = 'comments' THEN a.comment_count END DESC,
                CASE WHEN #{sort} = 'favorites' THEN a.favorite_count END DESC,
                CASE WHEN #{sort} = 'latest' THEN a.publish_time END DESC,
                f.gmt_create DESC,
                f.id DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<FeedArticleVO> selectFavoritePage(@Param("currentUserId") Long currentUserId,
                                           @Param("sort") String sort,
                                           @Param("offset") Integer offset,
                                           @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM bus_favorite f
            INNER JOIN bus_article a ON f.article_id = a.id
            WHERE f.user_id = #{currentUserId}
              AND a.status = 7
            """)
    Long selectFavoriteCount(@Param("currentUserId") Long currentUserId);

    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                u.avatar_url,
                a.team_id,
                t.team_name,
                t.avatar_url AS team_avatar_url,
                a.category_id,
                c.category_name,
                a.title,
                a.summary,
                a.content,
                a.type,
                a.video_url,
                a.cover_url,
                a.external_url,
                a.status,
                a.view_count,
                a.like_count,
                a.comment_count,
                a.favorite_count,
                a.share_count,
                1 AS liked,
                CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM bus_favorite f
                        WHERE f.article_id = a.id
                          AND f.user_id = #{currentUserId}
                    ) THEN 1
                    ELSE 0
                END AS favorited,
                a.publish_time,
                a.gmt_create,
                a.gmt_modified,
                l.gmt_create AS actionTime
            FROM bus_like l
            INNER JOIN bus_article a ON l.article_id = a.id
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            WHERE l.user_id = #{currentUserId}
              AND a.status = 7
            ORDER BY l.gmt_create DESC, l.id DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<FeedArticleVO> selectLikePage(@Param("currentUserId") Long currentUserId,
                                       @Param("offset") Integer offset,
                                       @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM bus_like l
            INNER JOIN bus_article a ON l.article_id = a.id
            WHERE l.user_id = #{currentUserId}
              AND a.status = 7
            """)
    Long selectLikeCount(@Param("currentUserId") Long currentUserId);

    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                u.avatar_url,
                a.team_id,
                t.team_name,
                t.avatar_url AS team_avatar_url,
                a.category_id,
                c.category_name,
                a.title,
                a.summary,
                a.content,
                a.type,
                a.video_url,
                a.cover_url,
                a.external_url,
                a.status,
                a.view_count,
                a.like_count,
                a.comment_count,
                a.favorite_count,
                a.share_count,
                CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM bus_like l
                        WHERE l.article_id = a.id
                          AND l.user_id = #{currentUserId}
                    ) THEN 1
                    ELSE 0
                END AS liked,
                CASE
                    WHEN EXISTS (
                        SELECT 1
                        FROM bus_favorite f
                        WHERE f.article_id = a.id
                          AND f.user_id = #{currentUserId}
                    ) THEN 1
                    ELSE 0
                END AS favorited,
                a.publish_time,
                a.gmt_create,
                a.gmt_modified,
                v.last_view_time AS actionTime
            FROM (
                SELECT article_id, MAX(gmt_create) AS last_view_time
                FROM bus_article_view_log
                WHERE user_id = #{currentUserId}
                GROUP BY article_id
            ) v
            INNER JOIN bus_article a ON v.article_id = a.id
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            WHERE a.status = 7
            ORDER BY v.last_view_time DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<FeedArticleVO> selectHistoryPage(@Param("currentUserId") Long currentUserId,
                                          @Param("offset") Integer offset,
                                          @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM (
                SELECT article_id
                FROM bus_article_view_log
                WHERE user_id = #{currentUserId}
                GROUP BY article_id
            ) v
            INNER JOIN bus_article a ON v.article_id = a.id
            WHERE a.status = 7
            """)
    Long selectHistoryCount(@Param("currentUserId") Long currentUserId);

    /**
     * 查询已发布稿件动态总数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_article a
            WHERE a.status = 7
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
              AND (#{authorId} IS NULL OR a.author_id = #{authorId})
              AND (#{categoryId} IS NULL OR a.category_id = #{categoryId})
              AND (#{startTime} IS NULL OR COALESCE(a.publish_time, a.gmt_create) >= #{startTime})
            """)
    Long selectCount(@Param("teamId") Long teamId,
                     @Param("authorId") Long authorId,
                     @Param("categoryId") Long categoryId,
                     @Param("startTime") LocalDateTime startTime);
}
