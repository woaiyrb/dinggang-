package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 站内通知实体，对应表 sys_notification。
 */
@Data
public class Notification {

    private Long id;

    private Long userId;

    private String title;

    private String content;

    private String bizType;

    private Long bizId;

    private Integer isRead;

    private LocalDateTime readTime;

    private LocalDateTime gmtCreate;
}
