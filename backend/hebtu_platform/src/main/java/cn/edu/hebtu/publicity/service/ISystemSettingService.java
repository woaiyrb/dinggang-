package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.SystemSettingVO;
import java.util.List;
import java.util.Map;

/**
 * 系统设置服务。
 */
public interface ISystemSettingService {

    List<SystemSettingVO> listSettings();

    void updateSettings(Map<String, Object> settings);
}
