package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.NotificationVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 站内通知数据库操作。
 */
@Mapper
public interface NotificationMapper {

    // Caller holds the announcement row lock, making missing-record repair idempotent.
    @Insert("""
            INSERT INTO sys_notification (user_id, title, content, biz_type, biz_id, is_read, read_time)
            SELECT #{userId}, LEFT(a.title, 100), LEFT(a.content, 1000),
                   'PLATFORM_ANNOUNCEMENT', a.id, 1, CURRENT_TIMESTAMP
            FROM sys_platform_announcement a
            WHERE a.id = #{announcementId} AND a.status = 1
              AND NOT EXISTS (SELECT 1 FROM sys_notification n
                  WHERE n.user_id = #{userId} AND n.biz_id = a.id
                    AND n.biz_type = 'PLATFORM_ANNOUNCEMENT')
            """)
    int insertMissingAnnouncementRead(@Param("userId") Long userId,
                                      @Param("announcementId") Long announcementId);

    /**
     * 分页查询当前用户通知。
     */
    @Select("""
            <script>
            SELECT
                id,
                user_id,
                title,
                content,
                biz_type,
                biz_id,
                is_read,
                read_time,
                gmt_create
            FROM sys_notification
            WHERE user_id = #{userId}
              <if test="unreadOnly">
                AND is_read = 0
              </if>
              <if test="bizType != null and bizType != ''">
                AND biz_type = #{bizType}
              </if>
              <if test="excludePlatformAnnouncement">
                AND UPPER(COALESCE(biz_type, '')) NOT IN ('PLATFORM_ANNOUNCEMENT', 'PLATFORM_ANNOUNCEMENT_REMIND')
              </if>
              <if test="category != null and category != ''">
                <choose>
                  <when test="category == 'like'">
                    AND (
                      LOWER(COALESCE(biz_type, '')) LIKE '%like%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%thumb%'
                    )
                  </when>
                  <when test="category == 'mention'">
                    AND (
                      LOWER(COALESCE(biz_type, '')) LIKE '%mention%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%at_me%'
                      OR title LIKE '%@%'
                      OR content LIKE '%@%'
                    )
                  </when>
                  <when test="category == 'reply'">
                    AND (
                      LOWER(COALESCE(biz_type, '')) LIKE '%reply%'
                      OR LOWER(COALESCE(biz_type, '')) = 'comment'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%article_comment%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%comment_reply%'
                    )
                  </when>
                  <when test="category == 'system'">
                    AND NOT (
                      LOWER(COALESCE(biz_type, '')) LIKE '%like%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%thumb%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%mention%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%at_me%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%reply%'
                      OR LOWER(COALESCE(biz_type, '')) = 'comment'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%article_comment%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%comment_reply%'
                      OR title LIKE '%@%'
                      OR content LIKE '%@%'
                    )
                  </when>
                </choose>
              </if>
            ORDER BY
              <choose>
                <when test="sort == 'old'">
                  gmt_create ASC
                </when>
                <when test="sort == 'unread'">
                  is_read ASC, gmt_create DESC
                </when>
                <when test="sort == 'read'">
                  is_read DESC, gmt_create DESC
                </when>
                <otherwise>
                  gmt_create DESC
                </otherwise>
              </choose>
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<NotificationVO> selectPageByUserId(@Param("userId") Long userId,
                                            @Param("unreadOnly") boolean unreadOnly,
                                            @Param("bizType") String bizType,
                                            @Param("category") String category,
                                            @Param("sort") String sort,
                                            @Param("excludePlatformAnnouncement") boolean excludePlatformAnnouncement,
                                            @Param("offset") Integer offset,
                                            @Param("pageSize") Integer pageSize);

    /**
     * 查询当前用户通知总数。
     */
    @Select("""
            <script>
            SELECT COUNT(1)
            FROM sys_notification
            WHERE user_id = #{userId}
              <if test="unreadOnly">
                AND is_read = 0
              </if>
              <if test="bizType != null and bizType != ''">
                AND biz_type = #{bizType}
              </if>
              <if test="excludePlatformAnnouncement">
                AND UPPER(COALESCE(biz_type, '')) NOT IN ('PLATFORM_ANNOUNCEMENT', 'PLATFORM_ANNOUNCEMENT_REMIND')
              </if>
              <if test="category != null and category != ''">
                <choose>
                  <when test="category == 'like'">
                    AND (
                      LOWER(COALESCE(biz_type, '')) LIKE '%like%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%thumb%'
                    )
                  </when>
                  <when test="category == 'mention'">
                    AND (
                      LOWER(COALESCE(biz_type, '')) LIKE '%mention%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%at_me%'
                      OR title LIKE '%@%'
                      OR content LIKE '%@%'
                    )
                  </when>
                  <when test="category == 'reply'">
                    AND (
                      LOWER(COALESCE(biz_type, '')) LIKE '%reply%'
                      OR LOWER(COALESCE(biz_type, '')) = 'comment'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%article_comment%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%comment_reply%'
                    )
                  </when>
                  <when test="category == 'system'">
                    AND NOT (
                      LOWER(COALESCE(biz_type, '')) LIKE '%like%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%thumb%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%mention%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%at_me%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%reply%'
                      OR LOWER(COALESCE(biz_type, '')) = 'comment'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%article_comment%'
                      OR LOWER(COALESCE(biz_type, '')) LIKE '%comment_reply%'
                      OR title LIKE '%@%'
                      OR content LIKE '%@%'
                    )
                  </when>
                </choose>
              </if>
            </script>
            """)
    Long selectCountByUserId(@Param("userId") Long userId,
                             @Param("unreadOnly") boolean unreadOnly,
                             @Param("bizType") String bizType,
                             @Param("category") String category,
                             @Param("excludePlatformAnnouncement") boolean excludePlatformAnnouncement);

    /**
     * 查询当前用户未读通知数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM sys_notification
            WHERE user_id = #{userId}
              AND is_read = 0
            """)
    Long selectUnreadCount(@Param("userId") Long userId);

    /**
     * 查询当前用户的一条通知。
     */
    @Select("""
            SELECT
                id,
                user_id,
                title,
                content,
                biz_type,
                biz_id,
                is_read,
                read_time,
                gmt_create
            FROM sys_notification
            WHERE id = #{notificationId}
              AND user_id = #{userId}
            """)
    NotificationVO selectByIdAndUserId(@Param("notificationId") Long notificationId,
                                       @Param("userId") Long userId);

    /**
     * 标记当前用户的一条通知为已读。
     */
    @Update("""
            UPDATE sys_notification
            SET is_read = 1,
                read_time = NOW()
            WHERE id = #{notificationId}
              AND user_id = #{userId}
              AND is_read = 0
            """)
    int markRead(@Param("notificationId") Long notificationId,
                 @Param("userId") Long userId);

    /**
     * 删除当前用户的一条通知。
     */
    @Delete("""
            DELETE FROM sys_notification
            WHERE id = #{notificationId}
              AND user_id = #{userId}
            """)
    int deleteByIdAndUserId(@Param("notificationId") Long notificationId,
                            @Param("userId") Long userId);

    @Update("""
            UPDATE sys_notification
            SET is_read = 1,
                read_time = NOW()
            WHERE user_id = #{userId}
              AND biz_type = #{bizType}
              AND biz_id = #{bizId}
              AND is_read = 0
            """)
    int markReadByBiz(@Param("userId") Long userId,
                      @Param("bizType") String bizType,
                      @Param("bizId") Long bizId);

    @Delete("""
            DELETE FROM sys_notification
            WHERE biz_type = #{bizType}
              AND biz_id = #{bizId}
              AND is_read = 0
            """)
    int deleteUnreadByBiz(@Param("bizType") String bizType,
                          @Param("bizId") Long bizId);

    /**
     * 新增站内通知。
     */
    @Insert("""
            INSERT INTO sys_notification (
                user_id,
                title,
                content,
                biz_type,
                biz_id,
                is_read
            ) VALUES (
                #{userId},
                #{title},
                #{content},
                #{bizType},
                #{bizId},
                0
            )
            """)
    int insertNotification(@Param("userId") Long userId,
                           @Param("title") String title,
                           @Param("content") String content,
                           @Param("bizType") String bizType,
                           @Param("bizId") Long bizId);

    @Insert("""
            INSERT INTO sys_notification (
                user_id,
                title,
                content,
                biz_type,
                biz_id,
                is_read
            )
            SELECT
                u.id,
                #{title},
                #{content},
                #{bizType},
                #{bizId},
                0
            FROM sys_user u
            LEFT JOIN sys_role r
              ON r.id = u.role_id
            WHERE u.status = 1
              AND COALESCE(r.role_code, '') NOT IN ('ADMIN', 'SYSTEM_ADMIN', 'PROPAGANDA_ADMIN', 'DEPARTMENT_ADMIN', 'STUDENT_ADMIN')
              AND NOT EXISTS (
                  SELECT 1
                  FROM sys_notification n
                  WHERE n.user_id = u.id
                    AND n.biz_type = #{bizType}
                    AND n.biz_id = #{bizId}
              )
            """)
    int insertNotificationForActiveUsers(@Param("title") String title,
                                         @Param("content") String content,
                                         @Param("bizType") String bizType,
                                         @Param("bizId") Long bizId);

    @Insert("""
            INSERT INTO sys_notification (
                user_id,
                title,
                content,
                biz_type,
                biz_id,
                is_read
            )
            SELECT DISTINCT
                n.user_id,
                #{title},
                #{content},
                #{remindBizType},
                #{bizId},
                0
            FROM sys_notification n
            INNER JOIN sys_user u
              ON u.id = n.user_id
             AND u.status = 1
            WHERE n.biz_type = #{sourceBizType}
              AND n.biz_id = #{bizId}
              AND n.is_read = 0
              AND NOT EXISTS (
                  SELECT 1
                  FROM sys_notification existing
                  WHERE existing.user_id = n.user_id
                    AND existing.biz_type = #{remindBizType}
                    AND existing.biz_id = #{bizId}
                    AND existing.is_read = 0
              )
            """)
    int insertReminderForUnreadAnnouncement(@Param("title") String title,
                                            @Param("content") String content,
                                            @Param("sourceBizType") String sourceBizType,
                                            @Param("remindBizType") String remindBizType,
                                            @Param("bizId") Long bizId);
}
