package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;
import java.util.Map;
import lombok.Data;

/**
 * User notification preference update request.
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class UserNotificationPreferenceRequest {

    private Map<String, Boolean> settings;

    private List<String> subscriptions;

    private List<Long> readAnnouncementIds;
}
