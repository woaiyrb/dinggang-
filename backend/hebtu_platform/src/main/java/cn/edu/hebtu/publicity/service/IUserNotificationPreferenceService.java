package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.UserNotificationPreferenceRequest;
import cn.edu.hebtu.publicity.entity.vo.UserNotificationPreferenceVO;

/**
 * Current user's notification preference service.
 */
public interface IUserNotificationPreferenceService {

    UserNotificationPreferenceVO getPreferences(Long userId);

    UserNotificationPreferenceVO updatePreferences(Long userId, UserNotificationPreferenceRequest request);
}
