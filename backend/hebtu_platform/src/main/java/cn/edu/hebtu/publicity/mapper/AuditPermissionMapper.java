package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.AuditPermission;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AuditPermissionMapper {

    @Select("""
        <script>
        SELECT id, user_id AS userId, audit_level AS auditLevel, target_team_id AS targetTeamId
        FROM bus_audit_permission
        <where>
            <if test="userId != null">
                user_id = #{userId}
            </if>
        </where>
        </script>
        """)
    List<AuditPermission> selectListByUserId(@Param("userId") Long userId);

    @Select("""
        <script>
        SELECT id, user_id AS userId, audit_level AS auditLevel, target_team_id AS targetTeamId
        FROM bus_audit_permission
        <where>
            <if test="userId != null">
                user_id = #{userId}
            </if>
            <if test="auditLevel != null">
                AND audit_level = #{auditLevel}
            </if>
        </where>
        ORDER BY audit_level ASC, id DESC
        LIMIT #{offset}, #{pageSize}
        </script>
        """)
    List<AuditPermission> selectPage(
            @Param("userId") Long userId,
            @Param("auditLevel") Integer auditLevel,
            @Param("offset") int offset,
            @Param("pageSize") int pageSize);

    @Select("""
        <script>
        SELECT COUNT(1)
        FROM bus_audit_permission
        <where>
            <if test="userId != null">
                user_id = #{userId}
            </if>
            <if test="auditLevel != null">
                AND audit_level = #{auditLevel}
            </if>
        </where>
        </script>
        """)
    long countPage(@Param("userId") Long userId, @Param("auditLevel") Integer auditLevel);

    @Insert("""
        INSERT INTO bus_audit_permission (user_id, audit_level, target_team_id)
        VALUES (#{p.userId}, #{p.auditLevel}, #{p.targetTeamId})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "p.id")
    int insert(@Param("p") AuditPermission permission);

    @Delete("DELETE FROM bus_audit_permission WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @Select("""
        SELECT user_id
        FROM bus_audit_permission
        WHERE audit_level = #{auditLevel}
          AND (target_team_id = #{teamId} OR target_team_id IS NULL)
        """)
    List<Long> selectUserIdsByLevelAndTeam(@Param("auditLevel") Integer auditLevel, @Param("teamId") Long teamId);
}
