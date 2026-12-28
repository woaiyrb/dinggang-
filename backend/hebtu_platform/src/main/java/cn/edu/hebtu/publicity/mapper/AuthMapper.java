package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 管理端认证数据访问。
 */
@Mapper
public interface AuthMapper {

    @Select("""
        SELECT
            u.id,
            u.username,
            u.password,
            u.nickname,
            u.avatar_url AS avatarUrl,
            u.role_id AS roleId,
            u.team_id AS teamId,
            u.status AS userStatus,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            r.role_level AS roleLevel,
            r.default_route AS defaultRoute,
            r.status AS roleStatus,
            t.team_name AS teamName,
            COALESCE(u.region_id, t.region_id) AS regionId,
            u.openid AS openid,
            u.oa_openid AS oaOpenid,
            u.unionid AS unionid
        FROM sys_user u
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON u.team_id = t.id
        WHERE u.username = #{username}
        LIMIT 1
        """)
    AuthUserPO selectAuthUserByUsername(@Param("username") String username);

    @Select("""
        SELECT
            u.id,
            u.username,
            u.password,
            u.nickname,
            u.avatar_url AS avatarUrl,
            u.role_id AS roleId,
            u.team_id AS teamId,
            u.status AS userStatus,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            r.role_level AS roleLevel,
            r.default_route AS defaultRoute,
            r.status AS roleStatus,
            t.team_name AS teamName,
            COALESCE(u.region_id, t.region_id) AS regionId,
            u.openid AS openid,
            u.oa_openid AS oaOpenid,
            u.unionid AS unionid
        FROM sys_user u
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON u.team_id = t.id
        WHERE u.openid = #{openid}
        LIMIT 1
        """)
    AuthUserPO selectAuthUserByOpenid(@Param("openid") String openid);

    @Select("""
        SELECT
            u.id,
            u.username,
            u.password,
            u.nickname,
            u.avatar_url AS avatarUrl,
            u.role_id AS roleId,
            u.team_id AS teamId,
            u.status AS userStatus,
            r.role_code AS roleCode,
            r.role_name AS roleName,
            r.role_level AS roleLevel,
            r.default_route AS defaultRoute,
            r.status AS roleStatus,
            t.team_name AS teamName,
            COALESCE(u.region_id, t.region_id) AS regionId,
            u.openid AS openid,
            u.oa_openid AS oaOpenid,
            u.unionid AS unionid
        FROM sys_user u
        LEFT JOIN sys_role r ON u.role_id = r.id
        LEFT JOIN sys_team t ON u.team_id = t.id
        WHERE u.id = #{userId}
        LIMIT 1
        """)
    AuthUserPO selectAuthUserById(@Param("userId") Long userId);

    @Update("""
        UPDATE sys_user
        SET last_login_time = NOW()
        WHERE id = #{userId}
        """)
    int updateLastLoginTime(@Param("userId") Long userId);

    @Update("""
        UPDATE sys_user
        SET openid = #{openid},
            unionid = #{unionid},
            gmt_modified = NOW()
        WHERE id = #{userId}
          AND (openid IS NULL OR openid = '')
        """)
    int bindOpenid(@Param("userId") Long userId, @Param("openid") String openid, @Param("unionid") String unionid);

    @Update("""
        UPDATE sys_user
        SET openid = NULL,
            unionid = NULL,
            gmt_modified = NOW()
        WHERE id = #{userId}
        """)
    int unbindOpenid(@Param("userId") Long userId);
}
