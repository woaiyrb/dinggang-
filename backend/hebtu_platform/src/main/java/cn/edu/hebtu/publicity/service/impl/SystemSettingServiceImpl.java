package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.HomeCarouselSlideVO;
import cn.edu.hebtu.publicity.entity.vo.SystemSettingVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ISystemSettingService;
import cn.edu.hebtu.publicity.service.PermissionService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 系统设置服务实现。
 */
@Service
@RequiredArgsConstructor
public class SystemSettingServiceImpl implements ISystemSettingService {

    private static final String CAROUSEL_SETTING_KEY = "site.carousel.slides";

    private final SystemSettingMapper systemSettingMapper;
    private final PermissionService permissionService;
    private final ObjectMapper objectMapper;

    @Override
    public List<SystemSettingVO> listSettings() {
        permissionService.requirePermission("setting:view");
        return systemSettingMapper.selectAll();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSettings(Map<String, Object> settings) {
        permissionService.requirePermission("setting:update");
        if (settings == null) {
            return;
        }
        Map<String, String> validated = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : settings.entrySet()) {
            String settingValue = serializeSettingValue(entry.getValue());
            validateSetting(entry.getKey(), settingValue);
            validated.put(entry.getKey(), settingValue);
        }
        validated.forEach((key, value) -> systemSettingMapper.upsert(key, value, null));
    }

    private void validateSetting(String settingKey, String settingValue) {
        if (!CAROUSEL_SETTING_KEY.equals(settingKey)) {
            return;
        }
        if (!hasEnabledCarouselSlide(settingValue)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "轮播图至少需要保留一张启用状态的配置");
        }
    }

    private boolean hasEnabledCarouselSlide(String settingValue) {
        try {
            List<HomeCarouselSlideVO> slides = objectMapper.readValue(
                settingValue,
                new TypeReference<List<HomeCarouselSlideVO>>() {
                }
            );
            return slides.stream()
                .anyMatch(slide -> Boolean.TRUE.equals(slide.getEnabled()));
        } catch (Exception exception) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "轮播图设置格式不正确");
        }
    }

    private String serializeSettingValue(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String text) {
            return text;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return String.valueOf(value);
        }
    }
}
