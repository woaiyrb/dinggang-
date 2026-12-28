package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.pojo.PlatformAnnouncement;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementReadStatVO;
import cn.edu.hebtu.publicity.entity.vo.PlatformAnnouncementVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 平台公告数据访问。
 */
@Mapper
public interface PlatformAnnouncementMapper {

    @Select("""
            <script>
            SELECT
                a.id,
                a.title,
                a.content,
                a.submission_enabled AS submissionEnabled,
                a.submission_requirements AS submissionRequirements,
                a.status,
                a.sort_no AS sortNo,
                a.publisher_id AS publisherId,
                COALESCE(u.nickname, u.username) AS publisherName,
                COALESCE(SUM(CASE
                    WHEN n.is_read = 1
                     AND COALESCE(nr.role_code, '') NOT IN ('ADMIN', 'SYSTEM_ADMIN', 'PROPAGANDA_ADMIN', 'DEPARTMENT_ADMIN', 'STUDENT_ADMIN')
                    THEN 1 ELSE 0 END), 0) AS readCount,
                COALESCE(SUM(CASE
                    WHEN n.is_read = 0
                     AND COALESCE(nr.role_code, '') NOT IN ('ADMIN', 'SYSTEM_ADMIN', 'PROPAGANDA_ADMIN', 'DEPARTMENT_ADMIN', 'STUDENT_ADMIN')
                    THEN 1 ELSE 0 END), 0) AS unreadCount,
                a.publish_time AS publishTime,
                a.gmt_create AS gmtCreate,
                a.gmt_modified AS gmtModified
            FROM sys_platform_announcement a
            LEFT JOIN sys_user u ON a.publisher_id = u.id
            LEFT JOIN sys_notification n
              ON n.biz_type = 'PLATFORM_ANNOUNCEMENT'
             AND n.biz_id = a.id
            LEFT JOIN sys_user nu
              ON nu.id = n.user_id
            LEFT JOIN sys_role nr
              ON nr.id = nu.role_id
            <where>
              <if test="keyword != null and keyword != ''">
                (
                  a.title LIKE CONCAT('%', #{keyword}, '%')
                  OR a.content LIKE CONCAT('%', #{keyword}, '%')
                  OR COALESCE(u.nickname, u.username) LIKE CONCAT('%', #{keyword}, '%')
                )
              </if>
            </where>
            GROUP BY a.id, a.title, a.content, a.submission_enabled, a.submission_requirements, a.status, a.sort_no,
                     a.publisher_id, COALESCE(u.nickname, u.username),
                     a.publish_time, a.gmt_create, a.gmt_modified
            ORDER BY a.publish_time DESC, a.id DESC
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<PlatformAnnouncementVO> selectAdminPage(
            @Param("keyword") String keyword,
            @Param("offset") Integer offset,
            @Param("pageSize") Integer pageSize);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM sys_platform_announcement a
            LEFT JOIN sys_user u ON a.publisher_id = u.id
            <where>
              <if test="keyword != null and keyword != ''">
                (
                  a.title LIKE CONCAT('%', #{keyword}, '%')
                  OR a.content LIKE CONCAT('%', #{keyword}, '%')
                  OR COALESCE(u.nickname, u.username) LIKE CONCAT('%', #{keyword}, '%')
                )
              </if>
            </where>
            </script>
            """)
    Long countAdminPage(@Param("keyword") String keyword);

    @Select("""
            <script>
            SELECT
                a.id,
                EXISTS (SELECT 1 FROM sys_notification nr
                    WHERE nr.biz_type = 'PLATFORM_ANNOUNCEMENT'
                      AND nr.biz_id = a.id AND nr.user_id = #{userId}
                      AND nr.is_read = 1) AS isRead,
                a.title,
                a.content,
                a.submission_enabled AS submissionEnabled,
                a.submission_requirements AS submissionRequirements,
                a.status,
                a.sort_no AS sortNo,
                a.publisher_id AS publisherId,
                COALESCE(u.nickname, u.username) AS publisherName,
                a.publish_time AS publishTime,
                a.gmt_create AS gmtCreate,
                a.gmt_modified AS gmtModified
            FROM sys_platform_announcement a
            LEFT JOIN sys_user u ON a.publisher_id = u.id
            WHERE a.status = 1
              <if test="keyword != null and keyword != ''">
                AND (
                    a.title LIKE CONCAT('%', #{keyword}, '%')
                    OR a.content LIKE CONCAT('%', #{keyword}, '%')
                    OR COALESCE(u.nickname, u.username) LIKE CONCAT('%', #{keyword}, '%')
                )
              </if>
              <if test="unreadOnly and userId != null">
                AND NOT EXISTS (
                    SELECT 1
                    FROM sys_notification n
                    WHERE n.biz_type = 'PLATFORM_ANNOUNCEMENT'
                      AND n.biz_id = a.id
                      AND n.user_id = #{userId}
                      AND n.is_read = 1
                )
              </if>
            ORDER BY a.publish_time DESC, a.id DESC
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<PlatformAnnouncementVO> selectPublishedPage(
            @Param("keyword") String keyword,
            @Param("userId") Long userId,
            @Param("unreadOnly") boolean unreadOnly,
            @Param("offset") Integer offset,
            @Param("pageSize") Integer pageSize);

    @Select("""
            <script>
            SELECT COUNT(1)
            FROM sys_platform_announcement a
            LEFT JOIN sys_user u ON a.publisher_id = u.id
            WHERE a.status = 1
              <if test="keyword != null and keyword != ''">
                AND (
                    a.title LIKE CONCAT('%', #{keyword}, '%')
                    OR a.content LIKE CONCAT('%', #{keyword}, '%')
                    OR COALESCE(u.nickname, u.username) LIKE CONCAT('%', #{keyword}, '%')
                )
              </if>
              <if test="unreadOnly and userId != null">
                AND NOT EXISTS (
                    SELECT 1
                    FROM sys_notification n
                    WHERE n.biz_type = 'PLATFORM_ANNOUNCEMENT'
                      AND n.biz_id = a.id
                      AND n.user_id = #{userId}
                      AND n.is_read = 1
                )
              </if>
            </script>
            """)
    Long countPublished(
            @Param("keyword") String keyword,
            @Param("userId") Long userId,
            @Param("unreadOnly") boolean unreadOnly);

    @Select("""
            SELECT
                t.id AS teamId,
                COALESCE(t.team_name, '未绑定分队') AS teamName,
                COALESCE(t.region, '-') AS region,
                COUNT(n.id) AS totalCount,
                COALESCE(SUM(CASE WHEN n.is_read = 1 THEN 1 ELSE 0 END), 0) AS readCount,
                COALESCE(SUM(CASE WHEN n.is_read = 0 THEN 1 ELSE 0 END), 0) AS unreadCount
            FROM sys_notification n
            INNER JOIN sys_user u
              ON u.id = n.user_id
            LEFT JOIN sys_role r
              ON r.id = u.role_id
            LEFT JOIN sys_team t
              ON t.id = u.team_id
            WHERE n.biz_type = 'PLATFORM_ANNOUNCEMENT'
              AND n.biz_id = #{announcementId}
              AND COALESCE(r.role_code, '') NOT IN ('ADMIN', 'SYSTEM_ADMIN', 'PROPAGANDA_ADMIN', 'DEPARTMENT_ADMIN', 'STUDENT_ADMIN')
            GROUP BY t.id, COALESCE(t.team_name, '未绑定分队'), COALESCE(t.region, '-')
            ORDER BY unreadCount DESC, teamName ASC
            """)
    List<PlatformAnnouncementReadStatVO> selectReadStats(@Param("announcementId") Long announcementId);

    @Select("""
            SELECT
                id,
                title,
                content,
                submission_enabled AS submissionEnabled,
                submission_requirements AS submissionRequirements,
                status,
                sort_no AS sortNo,
                publisher_id AS publisherId,
                publish_time AS publishTime,
                gmt_create AS gmtCreate,
                gmt_modified AS gmtModified
            FROM sys_platform_announcement
            WHERE id = #{id}
            LIMIT 1
            """)
    PlatformAnnouncement selectById(@Param("id") Long id);

    @Select("""
            SELECT id, title, content, status, sort_no AS sortNo,
                   submission_enabled AS submissionEnabled, submission_requirements AS submissionRequirements,
                   publisher_id AS publisherId, publish_time AS publishTime,
                   gmt_create AS gmtCreate, gmt_modified AS gmtModified
            FROM sys_platform_announcement WHERE id = #{id} FOR UPDATE
            """)
    PlatformAnnouncement selectByIdForUpdate(@Param("id") Long id);

    @Select("""
            SELECT a.id, a.title, a.content, a.status, a.sort_no AS sortNo,
                   a.submission_enabled AS submissionEnabled, a.submission_requirements AS submissionRequirements,
                   a.publisher_id AS publisherId, COALESCE(u.nickname, u.username) AS publisherName,
                   a.publish_time AS publishTime, a.gmt_create AS gmtCreate, a.gmt_modified AS gmtModified
            FROM sys_platform_announcement a LEFT JOIN sys_user u ON a.publisher_id = u.id
            WHERE a.id = #{id} AND a.status = 1
            """)
    PlatformAnnouncementVO selectPublishedById(@Param("id") Long id);

    @Insert("""
            INSERT INTO sys_platform_announcement (
                title,
                content,
                submission_enabled,
                submission_requirements,
                status,
                sort_no,
                publisher_id,
                publish_time
            ) VALUES (
                #{announcement.title},
                #{announcement.content},
                #{announcement.submissionEnabled},
                #{announcement.submissionRequirements},
                #{announcement.status},
                #{announcement.sortNo},
                #{announcement.publisherId},
                #{announcement.publishTime}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "announcement.id")
    int insert(@Param("announcement") PlatformAnnouncement announcement);

    @Update("""
            UPDATE sys_platform_announcement
            SET title = #{announcement.title},
                content = #{announcement.content},
                submission_enabled = #{announcement.submissionEnabled},
                submission_requirements = #{announcement.submissionRequirements},
                status = #{announcement.status},
                sort_no = #{announcement.sortNo}
            WHERE id = #{announcement.id}
            """)
    int update(@Param("announcement") PlatformAnnouncement announcement);

    @Delete("""
            DELETE FROM sys_platform_announcement
            WHERE id = #{id}
            """)
    int deleteById(@Param("id") Long id);

    @Update("""
            <script>
            UPDATE sys_platform_announcement
            SET sort_no = CASE id
                <foreach collection="items" item="item">
                    WHEN #{item.id} THEN #{item.sortNo}
                </foreach>
            END
            WHERE id IN
                <foreach collection="items" item="item" open="(" separator="," close=")">
                    #{item.id}
                </foreach>
            </script>
            """)
    int batchUpdateSort(@Param("items") List<SortRequest.Item> items);
}
