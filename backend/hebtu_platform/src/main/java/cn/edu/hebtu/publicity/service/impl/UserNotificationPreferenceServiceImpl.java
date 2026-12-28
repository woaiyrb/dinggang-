package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.UserNotificationPreferenceRequest;
import cn.edu.hebtu.publicity.entity.vo.UserNotificationPreferenceVO;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.service.IUserNotificationPreferenceService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Persists per-user notification preferences in sys_setting without adding a table.
 */
@Service
@RequiredArgsConstructor
public class UserNotificationPreferenceServiceImpl implements IUserNotificationPreferenceService {

    private static final String KEY_PREFIX = "user.notification.preferences.";
    private static final String DEFAULT_SUBSCRIPTION = "平台公告";
    private static final List<String> ALLOWED_SETTING_KEYS = List.of("site", "audit", "mention", "announcement");

    private final SystemSettingMapper systemSettingMapper;
    private final ObjectMapper objectMapper;

    @Override
    public UserNotificationPreferenceVO getPreferences(Long userId) {
        String raw = systemSettingMapper.selectValueByKey(settingKey(userId));
        if (!StringUtils.hasText(raw)) {
            return defaultPreferences();
        }
        try {
            UserNotificationPreferenceVO parsed = objectMapper.readValue(raw, UserNotificationPreferenceVO.class);
            return normalize(parsed);
        } catch (JsonProcessingException e) {
            return defaultPreferences();
        }
    }

    @Override
    public UserNotificationPreferenceVO updatePreferences(Long userId, UserNotificationPreferenceRequest request) {
        UserNotificationPreferenceVO current = getPreferences(userId);
        if (request != null) {
            if (request.getSettings() != null) {
                current.setSettings(mergeSettings(current.getSettings(), request.getSettings()));
            }
            if (request.getSubscriptions() != null) {
                current.setSubscriptions(normalizeSubscriptions(request.getSubscriptions()));
            }
            if (request.getReadAnnouncementIds() != null) {
                current.setReadAnnouncementIds(normalizeReadAnnouncementIds(request.getReadAnnouncementIds()));
            }
        }
        UserNotificationPreferenceVO normalized = normalize(current);
        systemSettingMapper.upsert(settingKey(userId), serialize(normalized), "用户通知偏好");
        return normalized;
    }

    private UserNotificationPreferenceVO normalize(UserNotificationPreferenceVO value) {
        if (value == null) {
            return defaultPreferences();
        }
        return UserNotificationPreferenceVO.builder()
            .settings(mergeSettings(defaultSettings(), value.getSettings()))
            .subscriptions(value.getSubscriptions() == null
                ? List.of(DEFAULT_SUBSCRIPTION)
                : normalizeSubscriptions(value.getSubscriptions()))
            .readAnnouncementIds(value.getReadAnnouncementIds() == null
                ? List.of()
                : normalizeReadAnnouncementIds(value.getReadAnnouncementIds()))
            .build();
    }

    private UserNotificationPreferenceVO defaultPreferences() {
        return UserNotificationPreferenceVO.builder()
            .settings(defaultSettings())
            .subscriptions(List.of(DEFAULT_SUBSCRIPTION))
            .readAnnouncementIds(List.of())
            .build();
    }

    private Map<String, Boolean> defaultSettings() {
        Map<String, Boolean> result = new LinkedHashMap<>();
        ALLOWED_SETTING_KEYS.forEach(key -> result.put(key, true));
        return result;
    }

    private Map<String, Boolean> mergeSettings(Map<String, Boolean> base, Map<String, Boolean> overrides) {
        Map<String, Boolean> result = new LinkedHashMap<>(defaultSettings());
        if (base != null) {
            base.forEach((key, value) -> {
                if (ALLOWED_SETTING_KEYS.contains(key) && value != null) {
                    result.put(key, value);
                }
            });
        }
        if (overrides != null) {
            overrides.forEach((key, value) -> {
                if (ALLOWED_SETTING_KEYS.contains(key) && value != null) {
                    result.put(key, value);
                }
            });
        }
        return result;
    }

    private List<String> normalizeSubscriptions(List<String> values) {
        List<String> result = new ArrayList<>();
        values.stream()
            .filter(Objects::nonNull)
            .map(String::trim)
            .filter(StringUtils::hasText)
            .distinct()
            .limit(30)
            .forEach(result::add);
        return result;
    }

    private List<Long> normalizeReadAnnouncementIds(List<Long> values) {
        return values.stream()
            .filter(Objects::nonNull)
            .filter(id -> id > 0)
            .distinct()
            .limit(1000)
            .toList();
    }

    private String serialize(UserNotificationPreferenceVO value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }

    private String settingKey(Long userId) {
        return KEY_PREFIX + userId;
    }
}
