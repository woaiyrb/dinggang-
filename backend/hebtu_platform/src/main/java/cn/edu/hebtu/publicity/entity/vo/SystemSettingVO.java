package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 系统设置展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class SystemSettingVO {

    private Long id;

    private String settingKey;

    private String settingValue;

    private String description;

    private LocalDateTime gmtModified;
}
