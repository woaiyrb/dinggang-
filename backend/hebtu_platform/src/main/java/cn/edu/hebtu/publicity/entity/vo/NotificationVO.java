package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 站内通知返回对象。
 */
@Data
public class NotificationVO {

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
