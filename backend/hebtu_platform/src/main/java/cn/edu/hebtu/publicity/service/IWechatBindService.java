package cn.edu.hebtu.publicity.service;

import java.util.Map;

public interface IWechatBindService {
    Map<String, String> generateBindQrCode(Long userId);
    void handleScanEvent(String sceneId, String openId);
}
