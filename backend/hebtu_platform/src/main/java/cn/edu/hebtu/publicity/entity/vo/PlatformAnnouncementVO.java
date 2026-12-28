package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 平台公告展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class PlatformAnnouncementVO {

    private Long id;

    private String title;

    private String content;

    private Boolean submissionEnabled;

    private String submissionRequirements;

    private Integer status;

    private Integer sortNo;

    private Long publisherId;

    private String publisherName;

    private Boolean isRead;

    private Long readCount;

    private Long unreadCount;

    private LocalDateTime publishTime;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
