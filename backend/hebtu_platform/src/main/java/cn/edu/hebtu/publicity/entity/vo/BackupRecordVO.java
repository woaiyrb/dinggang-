package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class BackupRecordVO {

    private Long id;

    private String backupName;

    private String fileUrl;

    private Long fileSize;

    private Integer backupType;

    private Integer status;

    private String remark;

    private LocalDateTime gmtCreate;
}
