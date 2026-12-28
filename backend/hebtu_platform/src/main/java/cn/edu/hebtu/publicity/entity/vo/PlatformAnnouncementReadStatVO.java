package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 平台公告分队阅读统计。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class PlatformAnnouncementReadStatVO {

    private Long teamId;

    private String teamName;

    private String region;

    private Long totalCount;

    private Long readCount;

    private Long unreadCount;
}
