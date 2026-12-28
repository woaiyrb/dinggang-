package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.service.IMiniBindService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import cn.binarywang.wx.miniapp.api.WxMaService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class MiniBindServiceImpl implements IMiniBindService {

    private final WxMaService wxMaService;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;

    private final Map<String, BindSession> sessionMap = new ConcurrentHashMap<>();

    private record BindSession(Long userId, long expireAt) {}

    @Override
    public Map<String, String> generateBindQrCode(Long userId) {
        try {
            String sceneId = UUID.randomUUID().toString().replace("-", "").substring(0, 27);
            String scene = "bind_" + sceneId;

            byte[] qrCodeBytes = wxMaService.getQrcodeService().createWxaCodeUnlimitBytes(
                    scene, "pages/home/index", false, null, 430, false, null, false);

            String base64QrCode = java.util.Base64.getEncoder().encodeToString(qrCodeBytes);

            sessionMap.put(sceneId, new BindSession(userId, System.currentTimeMillis() + 5 * 60 * 1000));
            log.info("Generated mini QR code for userId {} with sceneId {}. Current map size: {}", userId, sceneId, sessionMap.size());

            Map<String, String> result = new HashMap<>();
            result.put("sceneId", sceneId);
            result.put("qrCode", "data:image/png;base64," + base64QrCode);
            return result;
        } catch (Exception e) {
            log.error("Failed to generate mini QR code", e);
            throw new RuntimeException("生成小程序码失败", e);
        }
    }

    @Override
    public void handleScanEvent(String sceneId, String openId) {
        log.info("Received mini scan event. sceneId: {}, openId: {}. Current map size: {}", sceneId, openId, sessionMap.size());
        BindSession session = sessionMap.get(sceneId);
        if (session != null && session.expireAt() > System.currentTimeMillis()) {
            Long userId = session.userId();
            try {
                userMapper.updateMiniOpenidByUserId(userId, openId);
                log.info("Successfully bound mini openId {} to user {}", openId, userId);

                sessionMap.remove(sceneId);

                eventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatBindSuccessEvent(this, sceneId));
            } catch (org.springframework.dao.DuplicateKeyException e) {
                log.error("Failed to bind mini openId {} to user {}: already bound to another user", openId, userId);
                sessionMap.remove(sceneId);
                eventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatBindFailedEvent(this, sceneId, "该微信已被其他账号绑定！"));
            } catch (Exception e) {
                log.error("Failed to bind mini openId {} to user {}", openId, userId, e);
                sessionMap.remove(sceneId);
                eventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatBindFailedEvent(this, sceneId, "绑定失败，请稍后重试！"));
            }
        } else {
            log.warn("Invalid or expired mini sceneId: {}", sceneId);
            if (session != null) {
                sessionMap.remove(sceneId);
            }
        }
    }
}
