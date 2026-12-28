package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.PracticeMaterial;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialSummaryVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface PracticeMaterialMapper {
    String COLUMNS = "id, kind, author_id AS authorId, author_name AS authorName, team_id AS teamId, "
        + "team_name AS teamName, title, content, event_time AS eventTime, event_location AS eventLocation, "
        + "event_people AS eventPeople, event_description AS eventDescription, image_urls AS imageUrls, "
        + "submission_key AS submissionKey, submission_hash AS submissionHash, status, version, "
        + "decided_by AS decidedBy, decided_time AS decidedTime, submitted_time AS submittedTime";
    String FILTERS = """
        <if test="authorId != null">AND author_id = #{authorId}</if>
        <if test="kind != null">AND kind = #{kind}</if>
        <if test="status != null">AND status = #{status}</if>
        <if test="teamId != null">AND team_id = #{teamId}</if>
        <if test="keyword != null">
          AND (title LIKE CONCAT('%', #{keyword}, '%') OR content LIKE CONCAT('%', #{keyword}, '%')
            OR author_name LIKE CONCAT('%', #{keyword}, '%') OR team_name LIKE CONCAT('%', #{keyword}, '%')
            OR event_location LIKE CONCAT('%', #{keyword}, '%') OR event_people LIKE CONCAT('%', #{keyword}, '%')
            OR event_description LIKE CONCAT('%', #{keyword}, '%'))
        </if>
        """;

    @Select("""
        SELECT u.id, u.username, u.nickname, u.team_id AS teamId, u.status, r.role_code AS roleCode
        FROM sys_user u JOIN sys_role r ON r.id = u.role_id WHERE u.id = #{userId} FOR UPDATE
        """)
    UserVO selectAuthorForUpdate(@Param("userId") Long userId);

    @Select("SELECT id, team_name AS teamName, status FROM sys_team WHERE id = #{teamId} FOR UPDATE")
    SysTeam selectTeamForUpdate(@Param("teamId") Long teamId);

    @Select("""
        SELECT COUNT(1) FROM sys_attachment WHERE uploader_id = #{userId} AND file_url = #{url}
          AND file_type IN ('image/jpeg', 'image/png', 'image/gif', 'image/webp')
          AND file_size > 0 AND file_size <= 10485760
        """)
    int countOwnedImage(@Param("userId") Long userId, @Param("url") String url);

    @Insert("""
        INSERT INTO bus_practice_material (
          kind, author_id, author_name, team_id, team_name, title, content, event_time, event_location,
          event_people, event_description, image_urls, submission_key, submission_hash,
          status, version, submitted_time
        ) VALUES (
          #{kind}, #{authorId}, #{authorName}, #{teamId}, #{teamName}, #{title}, #{content}, #{eventTime},
          #{eventLocation}, #{eventPeople}, #{eventDescription}, #{imageUrls}, #{submissionKey}, #{submissionHash},
          'PENDING', 0, #{submittedTime}
        ) ON DUPLICATE KEY UPDATE id = id
        """)
    int insertIdempotent(PracticeMaterial material);

    @Select("SELECT " + COLUMNS + " FROM bus_practice_material WHERE author_id = #{authorId} AND submission_key = #{key}")
    PracticeMaterial selectByAuthorAndKey(@Param("authorId") Long authorId, @Param("key") String key);

    @Select("SELECT " + COLUMNS + " FROM bus_practice_material WHERE author_id = #{authorId} AND submission_key = #{key} FOR UPDATE")
    PracticeMaterial selectByAuthorAndKeyForUpdate(@Param("authorId") Long authorId, @Param("key") String key);

    @Select("<script>SELECT " + COLUMNS + " FROM bus_practice_material WHERE id = #{id} "
        + "<if test='authorId != null'>AND author_id = #{authorId}</if></script>")
    PracticeMaterial selectById(@Param("id") Long id, @Param("authorId") Long authorId);

    @Select("<script>SELECT " + COLUMNS + " FROM bus_practice_material WHERE 1 = 1 " + FILTERS
        + " ORDER BY submitted_time DESC, id DESC LIMIT #{offset}, #{pageSize}</script>")
    List<PracticeMaterial> selectPage(@Param("authorId") Long authorId, @Param("kind") String kind,
        @Param("status") String status, @Param("teamId") Long teamId, @Param("keyword") String keyword,
        @Param("offset") int offset, @Param("pageSize") int pageSize);

    @Select("<script>SELECT COUNT(1) FROM bus_practice_material WHERE 1 = 1 " + FILTERS + "</script>")
    long countPage(@Param("authorId") Long authorId, @Param("kind") String kind,
        @Param("status") String status, @Param("teamId") Long teamId, @Param("keyword") String keyword);

    @Select("""
        <script>SELECT COUNT(1) AS totalCount,
          COALESCE(SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END), 0) AS pendingCount,
          COALESCE(SUM(CASE WHEN status = 'ADOPTED' THEN 1 ELSE 0 END), 0) AS adoptedCount,
          COALESCE(SUM(CASE WHEN status = 'REJECTED' THEN 1 ELSE 0 END), 0) AS rejectedCount
        FROM bus_practice_material WHERE 1 = 1
        """ + FILTERS + "</script>")
    PracticeMaterialSummaryVO summarize(@Param("authorId") Long authorId, @Param("kind") String kind,
        @Param("status") String status, @Param("teamId") Long teamId, @Param("keyword") String keyword);

    @Update("""
        UPDATE bus_practice_material SET status = #{status}, version = version + 1,
          decided_by = #{adminId}, decided_time = #{decidedTime}
        WHERE id = #{id} AND version = #{version}
        """)
    int decide(@Param("id") Long id, @Param("status") String status, @Param("version") int version,
        @Param("adminId") Long adminId, @Param("decidedTime") LocalDateTime decidedTime);
}
