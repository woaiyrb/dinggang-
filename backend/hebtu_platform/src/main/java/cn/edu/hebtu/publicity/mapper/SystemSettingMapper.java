package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.SystemSettingVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 系统设置数据访问。
 */
@Mapper
public interface SystemSettingMapper {

    @Select("""
        SELECT id,
               setting_key AS settingKey,
               setting_value AS settingValue,
               description,
               gmt_modified AS gmtModified
        FROM sys_setting
        ORDER BY id ASC
        """)
    List<SystemSettingVO> selectAll();

    @Select("""
        SELECT setting_value
        FROM sys_setting
        WHERE setting_key = #{settingKey}
        LIMIT 1
        """)
    String selectValueByKey(@Param("settingKey") String settingKey);

    @Insert("""
        INSERT INTO sys_setting (setting_key, setting_value, description)
        VALUES (#{settingKey}, #{settingValue}, #{description})
        ON DUPLICATE KEY UPDATE
            setting_value = VALUES(setting_value),
            description = VALUES(description),
            gmt_modified = CURRENT_TIMESTAMP
        """)
    int upsert(@Param("settingKey") String settingKey,
               @Param("settingValue") String settingValue,
               @Param("description") String description);
}
