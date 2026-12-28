package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class SysBackupRecord {

    private Long id;

    private String backupName;

    private String fileUrl;

    private Long fileSize;

    private Integer backupType;

    private Integer status;

    private Long operatorId;

    private String remark;

    private LocalDateTime gmtCreate;
}
