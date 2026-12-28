package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.SysRegion;
import cn.edu.hebtu.publicity.entity.vo.RegionVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 区域数据访问。
 */
@Mapper
public interface RegionMapper {

    @Select("""
        SELECT id, region_code AS regionCode, region_name AS regionName,
               sort_no AS sortNo, status
        FROM sys_region
        ORDER BY sort_no ASC, id ASC
        """)
    List<RegionVO> selectAll();

    @Select("""
        SELECT id, region_code AS regionCode, region_name AS regionName,
               sort_no AS sortNo, status
        FROM sys_region
        WHERE status = 1
        ORDER BY sort_no ASC, id ASC
        """)
    List<RegionVO> selectActiveOptions();

    @Select("""
        SELECT id, region_code, region_name, sort_no, status
        FROM sys_region
        WHERE id = #{id}
        LIMIT 1
        """)
    SysRegion selectById(@Param("id") Long id);

    @Select("""
        SELECT COUNT(1)
        FROM sys_region
        WHERE region_name = #{regionName}
          AND (#{excludeId} IS NULL OR id <> #{excludeId})
        """)
    int countByName(@Param("regionName") String regionName, @Param("excludeId") Long excludeId);

    @Insert("""
        INSERT INTO sys_region (region_code, region_name, sort_no, status)
        VALUES (#{region.regionCode}, #{region.regionName}, #{region.sortNo}, #{region.status})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "region.id")
    int insert(@Param("region") SysRegion region);

    @Update("""
        UPDATE sys_region
        SET region_code = #{region.regionCode},
            region_name = #{region.regionName},
            sort_no = #{region.sortNo},
            status = #{region.status}
        WHERE id = #{region.id}
        """)
    int update(@Param("region") SysRegion region);

    @Update("""
        UPDATE sys_region
        SET status = 0
        WHERE id = #{id}
        """)
    int disable(@Param("id") Long id);
}
