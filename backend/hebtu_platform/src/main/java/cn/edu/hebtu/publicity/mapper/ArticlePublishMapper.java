package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import java.util.List;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 后台稿件管理与发布数据访问。
 */
@Mapper
public interface ArticlePublishMapper {

    /**
     * 分页查询管理端稿件列表。
     */
    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                a.team_id,
                t.team_name,
                a.category_id,
                c.category_code,
                c.category_name,
                a.title,
                a.summary,
                a.content,
                a.type,
                a.video_url,
                a.cover_url,
                a.external_url,
                a.status,
                CASE a.status
                    WHEN 0 THEN '待修改'
                    WHEN 1 THEN '分队宣传员审核中'
                    WHEN 2 THEN '驻县教师审核中'
                    WHEN 3 THEN '中心宣传员审核中'
                    WHEN 4 THEN '新闻宣传负责人审核中'
                    WHEN 5 THEN '中心负责人审核中'
                    WHEN 6 THEN '审核通过'
                    WHEN 7 THEN '已发布'
                    WHEN 8 THEN '已退回'
                    WHEN 9 THEN '已驳回'
                    WHEN 10 THEN '内容检测中'
                    ELSE '未知状态'
                END AS status_text,
                a.view_count,
                a.like_count,
                a.comment_count,
                a.favorite_count,
                a.share_count,
                a.publish_time,
                a.gmt_create,
                a.gmt_modified
            FROM bus_article a
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            WHERE (
                #{status} IS NULL
                OR (#{status} = -1 AND (a.status BETWEEN 1 AND 5 OR a.status = 10))
                OR a.status = #{status}
              )
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
              AND (#{categoryId} IS NULL OR a.category_id = #{categoryId})
              AND (#{startAt} IS NULL OR a.gmt_create >= #{startAt})
              AND (#{endBefore} IS NULL OR a.gmt_create < #{endBefore})
              AND (
                    #{keyword} IS NULL
                    OR a.title LIKE CONCAT('%', #{keyword}, '%')
                    OR a.summary LIKE CONCAT('%', #{keyword}, '%')
                    OR a.content LIKE CONCAT('%', #{keyword}, '%')
                  )
            ORDER BY a.gmt_modified DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<AuditArticleVO> selectArticles(@Param("status") Integer status,
                                        @Param("teamId") Long teamId,
                                        @Param("categoryId") Long categoryId,
                                        @Param("keyword") String keyword,
                                        @Param("startAt") LocalDateTime startAt,
                                        @Param("endBefore") LocalDateTime endBefore,
                                        @Param("offset") Integer offset,
                                        @Param("pageSize") Integer pageSize);

    /**
     * 查询管理端稿件总数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_article a
            WHERE (
                #{status} IS NULL
                OR (#{status} = -1 AND (a.status BETWEEN 1 AND 5 OR a.status = 10))
                OR a.status = #{status}
              )
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
              AND (#{categoryId} IS NULL OR a.category_id = #{categoryId})
              AND (#{startAt} IS NULL OR a.gmt_create >= #{startAt})
              AND (#{endBefore} IS NULL OR a.gmt_create < #{endBefore})
              AND (
                    #{keyword} IS NULL
                    OR a.title LIKE CONCAT('%', #{keyword}, '%')
                    OR a.summary LIKE CONCAT('%', #{keyword}, '%')
                    OR a.content LIKE CONCAT('%', #{keyword}, '%')
                  )
            """)
    Long selectArticleCount(@Param("status") Integer status,
                            @Param("teamId") Long teamId,
                            @Param("categoryId") Long categoryId,
                            @Param("keyword") String keyword,
                            @Param("startAt") LocalDateTime startAt,
                            @Param("endBefore") LocalDateTime endBefore);

    /**
     * 查询管理端稿件详情。
     */
    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                a.team_id,
                t.team_name,
                a.category_id,
                c.category_code,
                c.category_name,
                a.title,
                a.summary,
                a.content,
                a.type,
                a.video_url,
                a.cover_url,
                a.external_url,
                a.status,
                CASE a.status
                    WHEN 0 THEN '待修改'
                    WHEN 1 THEN '分队宣传员审核中'
                    WHEN 2 THEN '驻县教师审核中'
                    WHEN 3 THEN '中心宣传员审核中'
                    WHEN 4 THEN '新闻宣传负责人审核中'
                    WHEN 5 THEN '中心负责人审核中'
                    WHEN 6 THEN '审核通过'
                    WHEN 7 THEN '已发布'
                    WHEN 8 THEN '已退回'
                    WHEN 9 THEN '已驳回'
                    WHEN 10 THEN '内容检测中'
                    ELSE '未知状态'
                END AS status_text,
                a.view_count,
                a.like_count,
                a.comment_count,
                a.favorite_count,
                a.share_count,
                a.publish_time,
                a.gmt_create,
                a.gmt_modified
            FROM bus_article a
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            WHERE a.id = #{articleId}
            """)
    AuditArticleVO selectArticleDetail(@Param("articleId") Long articleId);

    /**
     * 查询稿件当前状态。
     */
    @Select("""
            SELECT status
            FROM bus_article
            WHERE id = #{articleId}
            """)
    Integer selectArticleStatus(@Param("articleId") Long articleId);

    /**
     * 查询稿件作者 ID。
     */
    @Select("""
            SELECT author_id
            FROM bus_article
            WHERE id = #{articleId}
            """)
    Long selectArticleAuthorId(@Param("articleId") Long articleId);

    /**
     * 查询稿件标题。
     */
    @Select("""
            SELECT title
            FROM bus_article
            WHERE id = #{articleId}
            """)
    String selectArticleTitle(@Param("articleId") Long articleId);

    /**
     * 更新稿件为已发布状态。
     */
      @Update("""
              UPDATE bus_article
              SET status = 7,
                  publish_time = NOW(),
                external_url = CASE
                    WHEN #{externalUrl} IS NULL OR #{externalUrl} = '' THEN external_url
                    ELSE #{externalUrl}
                END
            WHERE id = #{articleId}
            """)
    int publishArticle(@Param("articleId") Long articleId, @Param("externalUrl") String externalUrl);

    /**
     * 管理员删除稿件（无状态限制）。
     */
    @Delete("""
            DELETE FROM bus_article
            WHERE id = #{articleId}
            """)
    int deleteArticle(@Param("articleId") Long articleId);

    /**
     * 创建外部同步任务。
     */
    @Insert("""
            INSERT INTO sys_sync_task (
                biz_type,
                biz_id,
                target_platform,
                status,
                operator_id,
                request_payload
            ) VALUES (
                'ARTICLE',
                #{articleId},
                #{targetPlatform},
                0,
                #{operatorId},
                #{requestPayload}
            )
            """)
    int insertSyncTask(@Param("articleId") Long articleId,
                       @Param("targetPlatform") String targetPlatform,
                       @Param("operatorId") Long operatorId,
                       @Param("requestPayload") String requestPayload);

    /**
     * 创建已完成的外部同步任务记录。
     */
    @Insert("""
            INSERT INTO sys_sync_task (
                biz_type,
                biz_id,
                target_platform,
                status,
                operator_id,
                request_payload,
                response_body,
                external_id,
                finished_time
            ) VALUES (
                'ARTICLE',
                #{articleId},
                #{targetPlatform},
                1,
                #{operatorId},
                #{requestPayload},
                #{responseBody},
                #{externalId},
                NOW()
            )
            """)
    int insertCompletedSyncTask(@Param("articleId") Long articleId,
                                @Param("targetPlatform") String targetPlatform,
                                @Param("operatorId") Long operatorId,
                                @Param("requestPayload") String requestPayload,
                                @Param("responseBody") String responseBody,
                                @Param("externalId") String externalId);

    @Select("""
            SELECT external_id
            FROM sys_sync_task
            WHERE biz_type = 'ARTICLE'
              AND biz_id = #{articleId}
              AND target_platform = 'wechat'
              AND status = 1
            ORDER BY id DESC
            LIMIT 1
            """)
    String selectWechatPublishId(@Param("articleId") Long articleId);

    @Update("""
            UPDATE bus_article a
            JOIN sys_sync_task t ON a.id = t.biz_id
            SET a.external_url = #{externalUrl}
            WHERE t.external_id = #{msgId}
              AND t.target_platform = 'wechat'
              AND t.biz_type = 'ARTICLE'
            """)
    int updateArticleUrlByWechatMsgId(@Param("msgId") String msgId, @Param("externalUrl") String externalUrl);
}
