package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.AuditRecord;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 稿件审核数据库操作。
 */
@Mapper
public interface ArticleAuditMapper {

    /**
     * 分页查询待审核稿件。
     */
    @Select("""
            SELECT
                a.id,
                a.author_id,
                COALESCE(u.nickname, u.username) AS author_name,
                a.team_id,
                t.team_name,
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
                (#{status} IS NULL AND a.status BETWEEN 1 AND 5)
                OR (#{status} IS NOT NULL AND #{status} BETWEEN 1 AND 5 AND a.status = #{status})
            )
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
            ORDER BY a.gmt_modified DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<AuditArticleVO> selectTodos(@Param("status") Integer status,
                                     @Param("teamId") Long teamId,
                                     @Param("offset") Integer offset,
                                     @Param("pageSize") Integer pageSize);

    /**
     * 查询待审核稿件总数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_article a
            WHERE (
                (#{status} IS NULL AND a.status BETWEEN 1 AND 5)
                OR (#{status} IS NOT NULL AND #{status} BETWEEN 1 AND 5 AND a.status = #{status})
            )
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
            """)
    Long selectTodoCount(@Param("status") Integer status,
                         @Param("teamId") Long teamId);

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
     * 鏌ヨ绋夸欢鎵€灞炲垎闃?ID銆?
     */
    @Select("""
            SELECT team_id
            FROM bus_article
            WHERE id = #{articleId}
            """)
    Long selectArticleTeamId(@Param("articleId") Long articleId);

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
     * 查询已参与审核的人员 ID。
     */
    @Select("""
            SELECT DISTINCT auditor_id
            FROM bus_audit_record
            WHERE article_id = #{articleId}
              AND auditor_id IS NOT NULL
            """)
    List<Long> selectAuditParticipantIds(@Param("articleId") Long articleId);

    /**
     * 更新稿件审核状态。
     */
    @Update("""
            UPDATE bus_article
            SET status = #{status}
            WHERE id = #{articleId}
              AND status = #{expectedStatus}
            """)
    int updateArticleStatus(@Param("articleId") Long articleId,
                            @Param("expectedStatus") Integer expectedStatus,
                            @Param("status") Integer status);

    /**
     * 写入稿件审核记录。
     */
    @Insert("""
            INSERT INTO bus_audit_record (
                article_id,
                auditor_id,
                audit_step,
                action,
                from_status,
                to_status,
                comment,
                result_json
            ) VALUES (
                #{articleId},
                #{auditorId},
                #{auditStep},
                #{action},
                #{fromStatus},
                #{toStatus},
                #{comment},
                #{resultJson}
            )
            """)
    int insertAuditRecord(AuditRecord record);

    /**
     * 分页查询审核记录。
     */
    @Select("""
            SELECT
                r.id,
                r.article_id,
                a.title AS article_title,
                r.auditor_id,
                COALESCE(u.nickname, u.username) AS auditor_name,
                r.audit_step,
                r.audit_step AS stage_code,
                CASE r.audit_step
                    WHEN 0 THEN '内容检测'
                    WHEN 1 THEN '分队宣传员审核'
                    WHEN 2 THEN '驻县教师审核'
                    WHEN 3 THEN '中心宣传员审核'
                    WHEN 4 THEN '新闻宣传负责人审核'
                    WHEN 5 THEN '中心负责人审核'
                    ELSE '历史审核阶段'
                END AS stage_name,
                r.action,
                  CASE r.action
                      WHEN 1 THEN '通过'
                      WHEN 2 THEN '退回修改'
                      WHEN 3 THEN '驳回'
                      WHEN 4 THEN '撤销退回'
                      ELSE '未知'
                  END AS action_text,
                r.from_status,
                CASE r.from_status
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
                END AS from_status_text,
                r.to_status,
                CASE r.to_status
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
                END AS to_status_text,
                r.comment,
                r.result_json,
                r.gmt_create
            FROM bus_audit_record r
            LEFT JOIN bus_article a ON r.article_id = a.id
            LEFT JOIN sys_user u ON r.auditor_id = u.id
            WHERE (#{articleId} IS NULL OR r.article_id = #{articleId})
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
            ORDER BY r.gmt_create DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<AuditRecordVO> selectRecords(@Param("articleId") Long articleId,
                                      @Param("teamId") Long teamId,
                                      @Param("offset") Integer offset,
                                      @Param("pageSize") Integer pageSize);

    /**
     * 查询审核记录总数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_audit_record r
            LEFT JOIN bus_article a ON r.article_id = a.id
            WHERE (#{articleId} IS NULL OR r.article_id = #{articleId})
              AND (#{teamId} IS NULL OR a.team_id = #{teamId})
            """)
    Long selectRecordCount(@Param("articleId") Long articleId,
                           @Param("teamId") Long teamId);
}
