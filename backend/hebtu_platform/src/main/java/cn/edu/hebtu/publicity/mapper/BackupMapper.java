package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.SysBackupRecord;
import cn.edu.hebtu.publicity.entity.vo.BackupRecordVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BackupMapper {

    @Select("""
        SELECT id, backup_name AS backupName, file_url AS fileUrl, file_size AS fileSize,
               backup_type AS backupType, status, remark, gmt_create AS gmtCreate
        FROM sys_backup_record
        ORDER BY id DESC
        LIMIT #{offset}, #{pageSize}
        """)
    List<BackupRecordVO> selectPage(@Param("offset") int offset, @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(1) FROM sys_backup_record")
    long countPage();

    @Select("""
        SELECT id, backup_name, file_url, file_size, backup_type, status, operator_id, remark, gmt_create
        FROM sys_backup_record
        WHERE id = #{id}
        LIMIT 1
        """)
    SysBackupRecord selectById(@Param("id") Long id);

    @Insert("""
        INSERT INTO sys_backup_record (backup_name, file_url, file_size, backup_type, status, operator_id, remark)
        VALUES (#{record.backupName}, #{record.fileUrl}, #{record.fileSize}, #{record.backupType},
                #{record.status}, #{record.operatorId}, #{record.remark})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "record.id")
    int insert(@Param("record") SysBackupRecord record);

    @Delete("DELETE FROM sys_backup_record WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
