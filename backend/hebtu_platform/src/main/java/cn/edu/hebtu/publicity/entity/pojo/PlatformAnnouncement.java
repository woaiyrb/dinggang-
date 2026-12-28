package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 平台公告表 sys_platform_announcement。
 */
@Data
public class PlatformAnnouncement {

    private Long id;

    private String title;

    private String content;

    private Boolean submissionEnabled;

    private String submissionRequirements;

    private Integer status;

    private Integer sortNo;

    private Long publisherId;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
