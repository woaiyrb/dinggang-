package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.PdfAttachment;
import cn.edu.hebtu.publicity.entity.vo.TeamImageVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AttachmentMapper {
   String PDF_COLUMNS = "id, file_name AS fileName, original_name AS originalName, file_type AS fileType, file_url AS fileUrl, file_size AS fileSize, storage_key AS storageKey, biz_type AS bizType, biz_id AS bizId, uploader_id AS uploaderId";

   @Select({"SELECT id, file_name AS fileName, original_name AS originalName, file_type AS fileType, file_url AS fileUrl, file_size AS fileSize, storage_key AS storageKey, biz_type AS bizType, biz_id AS bizId, uploader_id AS uploaderId FROM sys_attachment WHERE BINARY file_url = BINARY #{fileUrl} LIMIT 2"})
   List<PdfAttachment> selectPdfRegistrationsByUrl(@Param("fileUrl") String fileUrl);

   @Select({"SELECT id, file_name AS fileName, original_name AS originalName, file_type AS fileType, file_url AS fileUrl, file_size AS fileSize, storage_key AS storageKey, biz_type AS bizType, biz_id AS bizId, uploader_id AS uploaderId FROM sys_attachment WHERE BINARY file_url = BINARY #{fileUrl} LIMIT 2 FOR UPDATE"})
   List<PdfAttachment> selectPdfRegistrationsByUrlForUpdate(@Param("fileUrl") String fileUrl);

   @Select({"SELECT id, file_name AS fileName, original_name AS originalName, file_type AS fileType, file_url AS fileUrl, file_size AS fileSize, storage_key AS storageKey, biz_type AS bizType, biz_id AS bizId, uploader_id AS uploaderId FROM sys_attachment WHERE BINARY storage_key = BINARY #{storageKey} LIMIT 2"})
   List<PdfAttachment> selectPdfRegistrationsByStorageKey(@Param("storageKey") String storageKey);

   @Update({"UPDATE sys_attachment SET biz_type = 'PDF_MANUAL', biz_id = #{manualId}\nWHERE id = #{attachment.id} AND uploader_id = #{uploaderId}\n  AND BINARY file_url = BINARY #{attachment.fileUrl}\n  AND BINARY storage_key = BINARY #{attachment.storageKey}\n  AND file_type = 'application/pdf'\n  AND ((biz_id IS NULL AND (biz_type IS NULL OR biz_type = '' OR biz_type IN ('PDF_MANUAL', 'attachment', 'user-attachment')))\n       OR (biz_type = 'PDF_MANUAL' AND biz_id = #{manualId}))\n"})
   int bindOwnedPdf(@Param("attachment") PdfAttachment attachment, @Param("uploaderId") Long uploaderId, @Param("manualId") Long manualId);

   @Insert({"INSERT INTO sys_attachment (\n    file_name, original_name, file_type, file_url, file_size,\n    storage_key, biz_type, biz_id, uploader_id\n) VALUES (\n    #{fileName}, #{originalName}, #{fileType}, #{fileUrl}, #{fileSize},\n    #{storageKey}, #{bizType}, #{bizId}, #{uploaderId}\n)\n"})
   int insert(@Param("fileName") String fileName, @Param("originalName") String originalName, @Param("fileType") String fileType, @Param("fileUrl") String fileUrl, @Param("fileSize") long fileSize, @Param("storageKey") String storageKey, @Param("bizType") String bizType, @Param("bizId") Long bizId, @Param("uploaderId") Long uploaderId);

   @Update({"UPDATE sys_attachment\nSET biz_id = #{bizId}\nWHERE storage_key = #{storageKey}\n  AND biz_type = #{bizType}\n"})
   int bindBiz(@Param("storageKey") String storageKey, @Param("bizType") String bizType, @Param("bizId") Long bizId);

   @Delete({"DELETE FROM sys_attachment WHERE biz_type = #{bizType} AND biz_id = #{bizId}"})
   int deleteByBiz(@Param("bizType") String bizType, @Param("bizId") Long bizId);

   @Delete({"DELETE FROM sys_attachment\nWHERE id = #{id}\n  AND biz_type = #{bizType}\n  AND biz_id = #{bizId}\n"})
   int deleteByIdAndBiz(@Param("id") Long id, @Param("bizType") String bizType, @Param("bizId") Long bizId);

   @Update({"UPDATE sys_attachment\nSET biz_type = #{bizType},\n    biz_id = #{bizId}\nWHERE file_url = #{fileUrl}\n"})
   int bindBizByUrl(@Param("fileUrl") String fileUrl, @Param("bizType") String bizType, @Param("bizId") Long bizId);

   @Select({"SELECT id,\n       file_url AS url,\n       file_name AS fileName,\n       file_type AS fileType,\n       file_size AS fileSize,\n       gmt_create AS gmtCreate\nFROM sys_attachment\nWHERE biz_type = #{bizType}\n  AND biz_id = #{bizId}\nORDER BY id ASC\n"})
   List<TeamImageVO> selectTeamImages(@Param("bizType") String bizType, @Param("bizId") Long bizId);

   @Select({"SELECT id,\n       file_url AS url,\n       file_name AS fileName,\n       file_type AS fileType,\n       file_size AS fileSize,\n       gmt_create AS gmtCreate\nFROM sys_attachment\nWHERE biz_type = #{bizType}\nORDER BY id DESC\nLIMIT #{limit}\n"})
   List<TeamImageVO> selectRecentByBizType(@Param("bizType") String bizType, @Param("limit") int limit);

   @Select({"SELECT id,\n       file_url AS url,\n       file_name AS fileName,\n       file_type AS fileType,\n       file_size AS fileSize,\n       gmt_create AS gmtCreate\nFROM sys_attachment\nWHERE biz_type = #{bizType}\n  AND biz_id = #{bizId}\n  AND file_url = #{fileUrl}\nORDER BY id DESC\nLIMIT 1\n"})
   TeamImageVO selectTeamImageByUrl(@Param("bizType") String bizType, @Param("bizId") Long bizId, @Param("fileUrl") String fileUrl);

   @Select({"SELECT COUNT(1)\nFROM sys_attachment\nWHERE biz_type = #{bizType}\n  AND biz_id = #{bizId}\n"})
   int countByBiz(@Param("bizType") String bizType, @Param("bizId") Long bizId);
}
