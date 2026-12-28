package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.event.WechatBindSuccessEvent;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IWechatBindService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.util.http.apache.DefaultApacheHttpClientBuilder;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.result.WxMpQrCodeTicket;
import me.chanjar.weixin.mp.config.impl.WxMpDefaultConfigImpl;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class WechatBindServiceImpl implements IWechatBindService {

    private static final int WECHAT_CONNECT_TIMEOUT_MILLIS = 2_000;
    private static final int WECHAT_SOCKET_TIMEOUT_MILLIS = 3_000;

    private final WxMpService wxMpService;
    private final UserMapper userMapper;
    private final ApplicationEventPublisher eventPublisher;

    // Local cache for sceneId -> userId. For a multi-node deployment, Redis should be used.
    private final Map<String, BindSession> sessionMap = new ConcurrentHashMap<>();

    private record BindSession(Long userId, long expireAt) {}

    @PostConstruct
    void configureWechatHttpTimeouts() {
        if (!(wxMpService.getWxMpConfigStorage() instanceof WxMpDefaultConfigImpl config)) {
            log.warn("WeChat Official Account config does not support bounded HTTP timeouts");
            return;
        }

        DefaultApacheHttpClientBuilder httpClientBuilder = DefaultApacheHttpClientBuilder.get();
        httpClientBuilder.setConnectionRequestTimeout(WECHAT_CONNECT_TIMEOUT_MILLIS);
        httpClientBuilder.setConnectionTimeout(WECHAT_CONNECT_TIMEOUT_MILLIS);
        httpClientBuilder.setSoTimeout(WECHAT_SOCKET_TIMEOUT_MILLIS);
        config.setRetrySleepMillis(0);
        config.setMaxRetryTimes(1);
        config.setApacheHttpClientBuilder(httpClientBuilder);
        wxMpService.initHttp();
    }

    @Override
    public Map<String, String> generateBindQrCode(Long userId) {
        try {
            String sceneId = UUID.randomUUID().toString().replace("-", "");
            // Expire in 5 minutes (300 seconds)
            WxMpQrCodeTicket ticket = wxMpService.getQrcodeService().qrCodeCreateTmpTicket(sceneId, 300);
            
            // Store mapping locally (5 min expire)
            sessionMap.put(sceneId, new BindSession(userId, System.currentTimeMillis() + 5 * 60 * 1000));
            log.info("Generated QR code for userId {} with sceneId {}. Current map size: {}", userId, sceneId, sessionMap.size());

            Map<String, String> result = new HashMap<>();
            result.put("sceneId", sceneId);
            result.put("qrUrl", wxMpService.getQrcodeService().qrCodePictureUrl(ticket.getTicket())); 
            return result;
        } catch (Exception e) {
            log.error("Failed to generate QR code", e);
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "微信公众号二维码生成失败，请检查配置或稍后重试", e);
        }
    }

    @Override
    public void handleScanEvent(String sceneId, String openId) {
        log.info("Received scan event. sceneId: {}, openId: {}. Current map size: {}", sceneId, openId, sessionMap.size());
        BindSession session = sessionMap.get(sceneId);
        if (session != null && session.expireAt() > System.currentTimeMillis()) {
            Long userId = session.userId();
            try {
                // Update db
                userMapper.updateOaOpenidByUserId(userId, openId);
                log.info("Successfully bound OA openId {} to user {}", openId, userId);
                
                // Remove from cache
                sessionMap.remove(sceneId);
                
                // Trigger Event for SSE
                eventPublisher.publishEvent(new WechatBindSuccessEvent(this, sceneId));
            } catch (org.springframework.dao.DuplicateKeyException e) {
                log.error("Failed to bind OA openId {} to user {}: already bound to another user", openId, userId);
                sessionMap.remove(sceneId);
                eventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatBindFailedEvent(this, sceneId, "该微信已被其他账号绑定！"));
            } catch (Exception e) {
                log.error("Failed to bind OA openId {} to user {}", openId, userId, e);
                sessionMap.remove(sceneId);
                eventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatBindFailedEvent(this, sceneId, "绑定失败，请稍后重试！"));
            }
        } else {
            log.warn("Invalid or expired sceneId: {}", sceneId);
            if (session != null) {
                sessionMap.remove(sceneId);
            }
        }
    }
}
