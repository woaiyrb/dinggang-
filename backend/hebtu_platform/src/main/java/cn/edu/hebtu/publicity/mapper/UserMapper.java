package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户数据访问。
 */
@Mapper
public interface UserMapper {

    @Select("""
        SELECT
            u.id,
            u.username,
            u.nickname,
            u.avatar_url AS avatarUrl,
            u.phone,
            u.role_id AS roleId,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            u.team_id AS teamId,
            t.team_name AS teamName,
            COALESCE(u.region_id, t.region_id) AS regionId,
            sr.region_name AS regionName,
            u.status,
            u.last_login_time AS lastLoginTime
        FROM sys_user u
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON u.team_id = t.id
        LEFT JOIN sys_region sr ON COALESCE(u.region_id, t.region_id) = sr.id
        WHERE (#{keyword} IS NULL OR u.username LIKE CONCAT('%', #{keyword}, '%')
            OR u.nickname LIKE CONCAT('%', #{keyword}, '%')
            OR u.phone LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{teamId} IS NULL OR u.team_id = #{teamId})
          AND (#{roleCode} IS NULL OR r.role_code = #{roleCode})
          AND (#{status} IS NULL OR u.status = #{status})
          AND (#{scopeTeamId} IS NULL OR u.team_id = #{scopeTeamId})
          AND (#{scopeRegionId} IS NULL OR COALESCE(u.region_id, t.region_id) = #{scopeRegionId})
        ORDER BY u.id ASC
        LIMIT #{offset}, #{pageSize}
        """)
    List<UserVO> selectPage(
        @Param("keyword") String keyword,
        @Param("teamId") Long teamId,
        @Param("roleCode") String roleCode,
        @Param("status") Integer status,
        @Param("scopeTeamId") Long scopeTeamId,
        @Param("scopeRegionId") Long scopeRegionId,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        SELECT COUNT(1)
        FROM sys_user u
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON u.team_id = t.id
        WHERE (#{keyword} IS NULL OR u.username LIKE CONCAT('%', #{keyword}, '%')
            OR u.nickname LIKE CONCAT('%', #{keyword}, '%')
            OR u.phone LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{teamId} IS NULL OR u.team_id = #{teamId})
          AND (#{roleCode} IS NULL OR r.role_code = #{roleCode})
          AND (#{status} IS NULL OR u.status = #{status})
          AND (#{scopeTeamId} IS NULL OR u.team_id = #{scopeTeamId})
          AND (#{scopeRegionId} IS NULL OR COALESCE(u.region_id, t.region_id) = #{scopeRegionId})
        """)
    long countPage(
        @Param("keyword") String keyword,
        @Param("teamId") Long teamId,
        @Param("roleCode") String roleCode,
        @Param("status") Integer status,
        @Param("scopeTeamId") Long scopeTeamId,
        @Param("scopeRegionId") Long scopeRegionId
    );

    @Select("""
        SELECT
            u.id,
            u.username,
            u.nickname,
            u.avatar_url AS avatarUrl,
            u.phone,
            u.role_id AS roleId,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            u.team_id AS teamId,
            t.team_name AS teamName,
            COALESCE(u.region_id, t.region_id) AS regionId,
            sr.region_name AS regionName,
            u.status,
            u.last_login_time AS lastLoginTime
        FROM sys_user u
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON u.team_id = t.id
        LEFT JOIN sys_region sr ON COALESCE(u.region_id, t.region_id) = sr.id
        WHERE u.id = #{id}
        LIMIT 1
        """)
    UserVO selectUserVoById(@Param("id") Long id);

    @Select("""
        SELECT id, username, password, nickname, avatar_url, phone, openid,
               role_id, team_id, region_id, status, last_login_time,
               gmt_create, gmt_modified
        FROM sys_user
        WHERE id = #{id}
        LIMIT 1
        """)
    SysUser selectById(@Param("id") Long id);

    @Select("SELECT id, username, nickname, role_id, team_id, status FROM sys_user WHERE id = #{id} FOR UPDATE")
    SysUser selectByIdForUpdate(@Param("id") Long id);

    @Select("""
        SELECT COUNT(1)
        FROM sys_user
        WHERE username = #{username}
          AND (#{excludeId} IS NULL OR id <> #{excludeId})
        """)
    int countByUsername(@Param("username") String username, @Param("excludeId") Long excludeId);

    @Select("""
        SELECT COUNT(1)
        FROM sys_user
        WHERE phone = #{phone}
          AND (#{excludeId} IS NULL OR id <> #{excludeId})
        """)
    int countByPhone(@Param("phone") String phone, @Param("excludeId") Long excludeId);

    @Insert("""
        INSERT INTO sys_user (
            username, password, nickname, avatar_url, phone, openid, role_id, team_id, region_id, status
        ) VALUES (
            #{user.username}, #{user.password}, #{user.nickname}, #{user.avatarUrl}, #{user.phone}, #{user.openid},
            #{user.roleId}, #{user.teamId}, #{user.regionId}, #{user.status}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "user.id")
    int insert(@Param("user") SysUser user);

    @Update("""
        UPDATE sys_user
        SET username = #{user.username},
            nickname = #{user.nickname},
            avatar_url = #{user.avatarUrl},
            phone = #{user.phone},
            role_id = #{user.roleId},
            team_id = #{user.teamId},
            region_id = #{user.regionId},
            status = #{user.status},
            password = CASE
                WHEN #{user.password} IS NULL OR #{user.password} = '' THEN password
                ELSE #{user.password}
            END
        WHERE id = #{user.id}
        """)
    int update(@Param("user") SysUser user);

    @Update("""
        UPDATE sys_user
        SET status = #{status}
        WHERE id = #{id}
        """)
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("""
        UPDATE sys_user
        SET role_id = #{roleId}
        WHERE id = #{id}
        """)
    int updatePrimaryRole(@Param("id") Long id, @Param("roleId") Long roleId);

    @Update("""
        UPDATE sys_user
        SET avatar_url = #{avatarUrl}
        WHERE id = #{id}
        """)
    int updateAvatarUrl(@Param("id") Long id, @Param("avatarUrl") String avatarUrl);

    @Update("""
        UPDATE sys_user
        SET avatar_url = CASE WHEN #{avatarUrlPresent} THEN #{avatarUrl} ELSE avatar_url END,
            phone = CASE WHEN #{phonePresent} THEN #{phone} ELSE phone END
        WHERE id = #{id}
        """)
    int updateCurrentProfile(
        @Param("id") Long id,
        @Param("avatarUrl") String avatarUrl,
        @Param("avatarUrlPresent") boolean avatarUrlPresent,
        @Param("phone") String phone,
        @Param("phonePresent") boolean phonePresent
    );

    @Delete("""
        DELETE FROM sys_user_role
        WHERE user_id = #{userId}
        """)
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("""
        INSERT IGNORE INTO sys_user_role (user_id, role_id)
        VALUES (#{userId}, #{roleId})
        """)
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Select("""
        SELECT DISTINCT role_id
        FROM (
            SELECT role_id
            FROM sys_user_role
            WHERE user_id = #{userId}
            UNION
            SELECT role_id
            FROM sys_user
            WHERE id = #{userId}
              AND role_id IS NOT NULL
        ) roles
        ORDER BY role_id ASC
        """)
    List<Long> selectRoleIds(@Param("userId") Long userId);

    @org.apache.ibatis.annotations.Select({
        "<script>",
        "SELECT oa_openid FROM sys_user",
        "WHERE id IN",
        "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>",
        "  #{id}",
        "</foreach>",
        "AND oa_openid IS NOT NULL AND oa_openid != '' AND status = 1",
        "</script>"
    })
    java.util.List<String> selectOaOpenIdsByUserIds(@org.apache.ibatis.annotations.Param("userIds") java.util.Set<Long> userIds);

    @org.apache.ibatis.annotations.Select({
        "SELECT oa_openid FROM sys_user",
        "WHERE oa_openid IS NOT NULL AND oa_openid != '' AND status = 1"
    })
    java.util.List<String> selectAllActiveOaOpenIds();

    @org.apache.ibatis.annotations.Update({
        "UPDATE sys_user SET oa_openid = #{oaOpenid}, gmt_modified = NOW()",
        "WHERE unionid = #{unionid} AND (oa_openid IS NULL OR oa_openid = '')"
    })
    int updateOaOpenidByUnionid(@Param("unionid") String unionid, @Param("oaOpenid") String oaOpenid);

    @org.apache.ibatis.annotations.Update({
        "UPDATE sys_user SET oa_openid = #{openId}, gmt_modified = NOW()",
        "WHERE id = #{userId}"
    })
    int updateOaOpenidByUserId(@Param("userId") Long userId, @Param("openId") String openId);

    @org.apache.ibatis.annotations.Select({
        "<script>",
        "SELECT openid FROM sys_user",
        "WHERE id IN",
        "<foreach collection='userIds' item='id' open='(' separator=',' close=')'>",
        "  #{id}",
        "</foreach>",
        "AND openid IS NOT NULL AND openid != '' AND status = 1",
        "</script>"
    })
    java.util.List<String> selectMiniOpenIdsByUserIds(@org.apache.ibatis.annotations.Param("userIds") java.util.Set<Long> userIds);

    @org.apache.ibatis.annotations.Select({
        "SELECT openid FROM sys_user",
        "WHERE openid IS NOT NULL AND openid != '' AND status = 1"
    })
    java.util.List<String> selectAllActiveMiniOpenIds();

    @org.apache.ibatis.annotations.Update({
        "UPDATE sys_user SET openid = #{openId}, gmt_modified = NOW()",
        "WHERE id = #{userId}"
    })
    int updateMiniOpenidByUserId(@Param("userId") Long userId, @Param("openId") String openId);
}
