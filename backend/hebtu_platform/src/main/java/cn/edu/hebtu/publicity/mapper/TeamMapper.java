package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 分队数据访问。
 */
@Mapper
public interface TeamMapper {

    @Select("""
        SELECT
            t.id,
            t.team_name AS teamName,
            t.avatar_url AS avatarUrl,
            t.region_id AS regionId,
            COALESCE(r.region_name, t.region) AS region,
            t.school_name AS schoolName,
            t.banner_url AS bannerUrl,
            t.cover_url AS coverUrl,
            t.intro,
            t.instructor_id AS instructorId,
            COALESCE(u.nickname, u.username) AS instructorName,
            t.sort_order AS sortOrder,
            t.status,
            t.is_featured AS isFeatured,
            t.featured_image_url AS featuredImageUrl
        FROM sys_team t
        LEFT JOIN sys_region r ON t.region_id = r.id
        LEFT JOIN sys_user u ON t.instructor_id = u.id
        WHERE (#{keyword} IS NULL OR t.team_name LIKE CONCAT('%', #{keyword}, '%')
            OR t.region LIKE CONCAT('%', #{keyword}, '%')
            OR r.region_name LIKE CONCAT('%', #{keyword}, '%')
            OR t.school_name LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{scopeTeamId} IS NULL OR t.id = #{scopeTeamId})
          AND (#{scopeRegionId} IS NULL OR t.region_id = #{scopeRegionId})
        ORDER BY t.sort_order ASC, t.id ASC
        LIMIT #{offset}, #{pageSize}
        """)
    List<TeamVO> selectPage(
        @Param("keyword") String keyword,
        @Param("scopeTeamId") Long scopeTeamId,
        @Param("scopeRegionId") Long scopeRegionId,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        SELECT COUNT(1)
        FROM sys_team t
        LEFT JOIN sys_region r ON t.region_id = r.id
        WHERE (#{keyword} IS NULL OR t.team_name LIKE CONCAT('%', #{keyword}, '%')
            OR t.region LIKE CONCAT('%', #{keyword}, '%')
            OR r.region_name LIKE CONCAT('%', #{keyword}, '%')
            OR t.school_name LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{scopeTeamId} IS NULL OR t.id = #{scopeTeamId})
          AND (#{scopeRegionId} IS NULL OR t.region_id = #{scopeRegionId})
        """)
    long countPage(
        @Param("keyword") String keyword,
        @Param("scopeTeamId") Long scopeTeamId,
        @Param("scopeRegionId") Long scopeRegionId
    );

    @Select("""
        SELECT
            t.id,
            t.team_name AS teamName,
            t.avatar_url AS avatarUrl,
            t.region_id AS regionId,
            COALESCE(r.region_name, t.region) AS region,
            t.school_name AS schoolName,
            t.banner_url AS bannerUrl,
            t.cover_url AS coverUrl,
            t.intro,
            t.instructor_id AS instructorId,
            COALESCE(u.nickname, u.username) AS instructorName,
            t.sort_order AS sortOrder,
            t.status,
            t.is_featured AS isFeatured,
            t.featured_image_url AS featuredImageUrl
        FROM sys_team t
        LEFT JOIN sys_region r ON t.region_id = r.id
        LEFT JOIN sys_user u ON t.instructor_id = u.id
        WHERE t.id = #{id}
        LIMIT 1
        """)
    TeamVO selectVoById(@Param("id") Long id);

    @Select("""
        SELECT id, team_name, avatar_url, region_id, region, school_name, banner_url,
               cover_url, intro, instructor_id, sort_order, status, is_featured, featured_image_url AS featuredImageUrl
         FROM sys_team
         WHERE id = #{id}
         LIMIT 1
        """)
    SysTeam selectById(@Param("id") Long id);

    @Select("""
        SELECT
            t.id,
            t.team_name AS teamName,
            t.avatar_url AS avatarUrl,
            t.region_id AS regionId,
            COALESCE(r.region_name, t.region) AS region,
            t.school_name AS schoolName,
            t.banner_url AS bannerUrl,
            t.cover_url AS coverUrl,
            t.intro,
            t.instructor_id AS instructorId,
            COALESCE(u.nickname, u.username) AS instructorName,
            t.sort_order AS sortOrder,
            t.status,
            t.is_featured AS isFeatured,
            t.featured_image_url AS featuredImageUrl
        FROM sys_team t
        LEFT JOIN sys_region r ON t.region_id = r.id
        LEFT JOIN sys_user u ON t.instructor_id = u.id
        WHERE t.status = 1
        ORDER BY t.sort_order ASC, t.id ASC
        """)
    List<TeamVO> selectActiveOptions();

    @Select("""
        SELECT COUNT(1)
        FROM sys_team
        WHERE team_name = #{teamName}
          AND (#{excludeId} IS NULL OR id <> #{excludeId})
        """)
    int countByName(@Param("teamName") String teamName, @Param("excludeId") Long excludeId);

    @Insert("""
        INSERT INTO sys_team (
            team_name, region_id, region, school_name, banner_url,
            cover_url, intro, instructor_id, sort_order, status, is_featured, featured_image_url
        ) VALUES (
            #{team.teamName}, #{team.regionId}, #{team.region}, #{team.schoolName}, #{team.bannerUrl},
            #{team.coverUrl}, #{team.intro}, #{team.instructorId}, #{team.sortOrder}, #{team.status}, #{team.isFeatured}, #{team.featuredImageUrl}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "team.id")
    int insert(@Param("team") SysTeam team);

    @Update("""
        UPDATE sys_team
        SET team_name = #{team.teamName},
            region_id = #{team.regionId},
            region = #{team.region},
            school_name = #{team.schoolName},
            banner_url = #{team.bannerUrl},
            cover_url = #{team.coverUrl},
            intro = #{team.intro},
            instructor_id = #{team.instructorId},
            sort_order = #{team.sortOrder},
            status = #{team.status},
            is_featured = #{team.isFeatured},
            featured_image_url = #{team.featuredImageUrl}
        WHERE id = #{team.id}
        """)
    int update(@Param("team") SysTeam team);

    @Update("""
        UPDATE sys_team
        SET status = 0
        WHERE id = #{id}
        """)
    int disable(@Param("id") Long id);

    @Update("""
        UPDATE sys_team
        SET instructor_id = #{instructorId}
        WHERE id = #{id}
        """)
    int updateInstructor(@Param("id") Long id, @Param("instructorId") Long instructorId);

    @Update("""
        UPDATE sys_team
        SET is_featured = #{isFeatured},
            featured_image_url = #{featuredImageUrl}
        WHERE id = #{id}
        """)
    int updateFeatured(@Param("id") Long id, @Param("isFeatured") Integer isFeatured, @Param("featuredImageUrl") String featuredImageUrl);

    @Update("""
        UPDATE sys_team
        SET avatar_url = #{avatarUrl}
        WHERE id = #{id}
        """)
    int updateAvatar(@Param("id") Long id, @Param("avatarUrl") String avatarUrl);
}
