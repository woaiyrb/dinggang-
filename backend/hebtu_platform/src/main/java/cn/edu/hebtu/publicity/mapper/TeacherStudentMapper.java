package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.dto.TeacherStudentRequest;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface TeacherStudentMapper {
    String COLUMNS = "u.id, u.username, u.nickname, u.avatar_url AS avatarUrl, u.phone, "
        + "r.role_code AS roleCode, r.role_name AS roleName, u.team_id AS teamId, t.team_name AS teamName, "
        + "u.region_id AS regionId, u.status, u.last_login_time AS lastLoginTime";
    String JOINS = " FROM sys_user u JOIN sys_role r ON r.id = u.role_id JOIN sys_team t ON t.id = u.team_id ";
    String SCOPE = """
        r.role_code IN ('STUDENT', 'INTERN', 'STUDENT_CAPTAIN')
        AND t.status = 1 AND (t.instructor_id = #{teacherId} OR t.id = #{boundTeamId})
        AND NOT EXISTS (
          SELECT 1 FROM sys_user_role ur JOIN sys_role extra_role ON extra_role.id = ur.role_id
          WHERE ur.user_id = u.id AND extra_role.role_code NOT IN ('STUDENT', 'INTERN', 'STUDENT_CAPTAIN')
        )
        AND NOT EXISTS (
          SELECT 1 FROM bus_audit_permission ap WHERE ap.user_id = u.id
            AND (ap.audit_level >= 2 OR (ap.audit_level = 1
              AND (ap.target_team_id IS NULL OR ap.target_team_id != u.team_id)))
        )
        """;
    String FILTERS = """
        <if test="teamId != null">AND u.team_id = #{teamId}</if>
        <if test="status != null">AND u.status = #{status}</if>
        <if test="keyword != null">
          AND (u.username LIKE CONCAT('%', #{keyword}, '%') OR u.nickname LIKE CONCAT('%', #{keyword}, '%')
            OR u.phone LIKE CONCAT('%', #{keyword}, '%'))
        </if>
        """;

    @Select("""
        SELECT u.id, u.team_id AS teamId, u.status, r.role_code AS roleCode
        FROM sys_user u JOIN sys_role r ON r.id = u.role_id WHERE u.id = #{teacherId} FOR UPDATE
        """)
    UserVO selectTeacherForUpdate(@Param("teacherId") Long teacherId);

    @Select("""
        SELECT t.id, t.team_name AS teamName, t.region_id AS regionId,
               COALESCE(r.region_name, t.region) AS region, t.school_name AS schoolName,
               t.instructor_id AS instructorId, t.status
        FROM sys_team t LEFT JOIN sys_region r ON r.id = t.region_id
        WHERE t.status = 1 AND (t.instructor_id = #{teacherId} OR t.id = #{boundTeamId})
        ORDER BY t.sort_order ASC, t.id ASC
        """)
    List<TeamVO> selectManagedTeams(@Param("teacherId") Long teacherId, @Param("boundTeamId") Long boundTeamId);

    @Select("""
        SELECT id, team_name AS teamName, region_id AS regionId, instructor_id AS instructorId, status
        FROM sys_team WHERE id = #{teamId} AND status = 1
          AND (instructor_id = #{teacherId} OR id = #{boundTeamId}) FOR UPDATE
        """)
    SysTeam selectManagedTeamForUpdate(@Param("teacherId") Long teacherId,
        @Param("boundTeamId") Long boundTeamId, @Param("teamId") Long teamId);

    @Select("<script>SELECT " + COLUMNS + JOINS + " WHERE " + SCOPE + FILTERS
        + " ORDER BY u.id ASC LIMIT #{offset}, #{pageSize}</script>")
    List<UserVO> selectStudents(@Param("teacherId") Long teacherId, @Param("boundTeamId") Long boundTeamId,
        @Param("keyword") String keyword, @Param("teamId") Long teamId, @Param("status") Integer status,
        @Param("offset") int offset, @Param("pageSize") int pageSize);

    @Select("<script>SELECT COUNT(1)" + JOINS + " WHERE " + SCOPE + FILTERS + "</script>")
    long countStudents(@Param("teacherId") Long teacherId, @Param("boundTeamId") Long boundTeamId,
        @Param("keyword") String keyword, @Param("teamId") Long teamId, @Param("status") Integer status);

    @Select("SELECT " + COLUMNS + JOINS + " WHERE " + SCOPE + " AND u.id = #{studentId}")
    UserVO selectStudent(@Param("teacherId") Long teacherId, @Param("boundTeamId") Long boundTeamId,
        @Param("studentId") Long studentId);

    @Select("SELECT " + COLUMNS + JOINS + " WHERE " + SCOPE + " AND u.id = #{studentId} FOR UPDATE")
    UserVO selectStudentForUpdate(@Param("teacherId") Long teacherId, @Param("boundTeamId") Long boundTeamId,
        @Param("studentId") Long studentId);

    @Update("""
        UPDATE sys_user SET username = #{request.username}, nickname = #{request.nickname}, phone = #{request.phone},
          team_id = #{request.teamId}, region_id = #{regionId}, status = #{request.status}
        WHERE id = #{studentId}
        """)
    int updateStudent(@Param("studentId") Long studentId, @Param("request") TeacherStudentRequest request,
        @Param("regionId") Long regionId);

    @Update("UPDATE sys_user SET password = #{password} WHERE id = #{studentId}")
    int updatePassword(@Param("studentId") Long studentId, @Param("password") String password);
}
