package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.pojo.SysBackupRecord;
import cn.edu.hebtu.publicity.entity.vo.BackupRecordVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.BackupMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IBackupService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.sql.DataSource;
import lombok.Generated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class BackupServiceImpl implements IBackupService {
   @Generated
   private static final Logger log = LoggerFactory.getLogger(BackupServiceImpl.class);
   private static final int DEFAULT_PAGE_NO = 1;
   private static final int DEFAULT_PAGE_SIZE = 10;
   private static final int MAX_PAGE_SIZE = 100;
   private static final Set<String> BACKUP_TABLES = Set.of("sys_role", "sys_permission", "sys_role_permission", "sys_region", "sys_team", "sys_user", "bus_category", "bus_article", "bus_pdf_manual", "sys_attachment", "sys_backup_record");
   private final BackupMapper backupMapper;
   private final PermissionService permissionService;
   private final DataSource dataSource;
   @Value("${app.backup.dir:backups}")
   private String backupDir;

   public PageVO<BackupRecordVO> pageBackups(Integer pageNo, Integer pageSize) {
      this.permissionService.requirePermission("backup:view");
      int safePageNo = this.normalizePageNo(pageNo);
      int safePageSize = this.normalizePageSize(pageSize);
      int offset = (safePageNo - 1) * safePageSize;
      return new PageVO<BackupRecordVO>(this.backupMapper.selectPage(offset, safePageSize), safePageNo, safePageSize, this.backupMapper.countPage());
   }

   public IdResponseVO exportBackup() {
      this.permissionService.requirePermission("backup:export");
      String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
      String backupName = "platform_backup_" + timestamp + ".zip";
      Path folder = Paths.get(this.backupDir).toAbsolutePath().normalize();
      Path target = folder.resolve(backupName);

      try {
         Files.createDirectories(folder);
         this.writeBackupZip(target);
      } catch (Exception ex) {
         throw new BusinessException(ResultCode.INTERNAL_ERROR, "备份导出失败：" + ex.getMessage());
      }

      SysBackupRecord record = new SysBackupRecord();
      record.setBackupName(backupName);
      record.setFileUrl(target.toString());

      try {
         record.setFileSize(Files.size(target));
      } catch (IOException var7) {
         record.setFileSize(0L);
      }

      record.setBackupType(2);
      record.setStatus(1);
      record.setOperatorId((Long)UserContext.getCurrentUser().map((user) -> user.getUserId()).orElse(null));
      record.setRemark("手动导出 ZIP，包含核心业务表 CSV");
      this.backupMapper.insert(record);
      return new IdResponseVO(record.getId());
   }

   public Resource loadBackupFile(Long id) {
      this.permissionService.requirePermission("backup:export");
      SysBackupRecord record = this.requireRecord(id);
      Path file = Paths.get(record.getFileUrl()).toAbsolutePath().normalize();
      if (!Files.exists(file, new LinkOption[0])) {
         throw new BusinessException(ResultCode.NOT_FOUND, "备份文件不存在");
      } else {
         return new FileSystemResource(file);
      }
   }

   public String resolveBackupFileName(Long id) {
      this.permissionService.requirePermission("backup:export");
      return this.requireRecord(id).getBackupName();
   }

   public void deleteBackup(Long id) {
      this.permissionService.requirePermission("backup:delete");
      SysBackupRecord record = this.requireRecord(id);
      this.backupMapper.deleteById(id);
      if (StringUtils.hasText(record.getFileUrl())) {
         try {
            Files.deleteIfExists(Paths.get(record.getFileUrl()));
         } catch (IOException ex) {
            log.warn("备份文件删除失败: {}", record.getFileUrl(), ex);
         }
      }

   }

   private void writeBackupZip(Path target) throws Exception {
      ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(target), StandardCharsets.UTF_8);

      try {
         Connection connection = this.dataSource.getConnection();

         try {
            for(String table : BACKUP_TABLES) {
               if (this.tableExists(connection, table)) {
                  zip.putNextEntry(new ZipEntry(table + ".csv"));
                  this.writeTableCsv(connection, table, zip);
                  zip.closeEntry();
               }
            }
         } catch (Throwable var8) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (Throwable var9) {
         try {
            zip.close();
         } catch (Throwable var6) {
            var9.addSuppressed(var6);
         }

         throw var9;
      }

      zip.close();
   }

   private boolean tableExists(Connection connection, String table) throws Exception {
      ResultSet rs = connection.getMetaData().getTables(connection.getCatalog(), (String)null, table, new String[]{"TABLE"});

      boolean var4;
      try {
         var4 = rs.next();
      } catch (Throwable var7) {
         if (rs != null) {
            try {
               rs.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (rs != null) {
         rs.close();
      }

      return var4;
   }

   private void writeTableCsv(Connection connection, String table, ZipOutputStream zip) throws Exception {
      Statement statement = connection.createStatement();

      try {
         ResultSet rs = statement.executeQuery("SELECT * FROM `" + table + "`");

         try {
            BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(zip, StandardCharsets.UTF_8));
            ResultSetMetaData meta = rs.getMetaData();
            int columns = meta.getColumnCount();

            for(int i = 1; i <= columns; ++i) {
               if (i > 1) {
                  writer.write(44);
               }

               writer.write(this.escapeCsv(meta.getColumnLabel(i)));
            }

            writer.newLine();

            while(rs.next()) {
               for(int i = 1; i <= columns; ++i) {
                  if (i > 1) {
                     writer.write(44);
                  }

                  Object value = rs.getObject(i);
                  writer.write(this.escapeCsv(value == null ? "" : String.valueOf(value)));
               }

               writer.newLine();
            }

            writer.flush();
         } catch (Throwable var13) {
            if (rs != null) {
               try {
                  rs.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }
            }

            throw var13;
         }

         if (rs != null) {
            rs.close();
         }
      } catch (Throwable var14) {
         if (statement != null) {
            try {
               statement.close();
            } catch (Throwable var11) {
               var14.addSuppressed(var11);
            }
         }

         throw var14;
      }

      if (statement != null) {
         statement.close();
      }

   }

   private String escapeCsv(String value) {
      String escaped = value.replace("\"", "\"\"");
      return !escaped.contains(",") && !escaped.contains("\"") && !escaped.contains("\n") && !escaped.contains("\r") ? escaped : "\"" + escaped + "\"";
   }

   private SysBackupRecord requireRecord(Long id) {
      if (id != null && id > 0L) {
         SysBackupRecord record = this.backupMapper.selectById(id);
         if (record == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "备份记录不存在");
         } else {
            return record;
         }
      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "备份 ID 不能为空");
      }
   }

   private int normalizePageNo(Integer pageNo) {
      return pageNo != null && pageNo >= 1 ? pageNo : 1;
   }

   private int normalizePageSize(Integer pageSize) {
      return pageSize != null && pageSize >= 1 ? Math.min(pageSize, 100) : 10;
   }

   @Generated
   public BackupServiceImpl(final BackupMapper backupMapper, final PermissionService permissionService, final DataSource dataSource) {
      this.backupMapper = backupMapper;
      this.permissionService = permissionService;
      this.dataSource = dataSource;
   }
}
