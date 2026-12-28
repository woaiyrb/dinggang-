package cn.edu.hebtu.publicity.listener;

import cn.edu.hebtu.publicity.config.WechatOfficialProperties;
import cn.edu.hebtu.publicity.entity.enums.WechatNotifyType;
import cn.edu.hebtu.publicity.event.WechatNotifyEvent;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.utils.WechatMpUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WechatNotifyEventListener {

    private static final String CHANNEL_OA = "oa";
    private static final String CHANNEL_KEY = "notification.channel";

    private final UserMapper userMapper;
    private final WechatMpUtils wechatMpUtils;
    private final WechatOfficialProperties wechatOfficialProperties;
    private final SystemSettingMapper systemSettingMapper;

    @Async
    @EventListener
    public void handleWechatNotifyEvent(WechatNotifyEvent event) {
        String channel = systemSettingMapper.selectValueByKey(CHANNEL_KEY);
        if (!CHANNEL_OA.equals(channel)) {
            return;
        }

        log.info("接收到微信异步通知事件: type={}, receiverIds={}", event.getNotifyType(), event.getReceiverIds());
        
        List<String> openIds;
        if (event.getNotifyType() == WechatNotifyType.PLATFORM_ANNOUNCEMENT && (event.getReceiverIds() == null || event.getReceiverIds().isEmpty())) {
            openIds = userMapper.selectAllActiveOaOpenIds();
        } else {
            if (event.getReceiverIds() == null || event.getReceiverIds().isEmpty()) {
                return;
            }
            openIds = userMapper.selectOaOpenIdsByUserIds(event.getReceiverIds());
        }

        if (openIds == null || openIds.isEmpty()) {
            log.info("未找到符合条件的接收者 openId, 停止发送微信通知。");
            return;
        }

        String templateId = getTemplateId(event.getNotifyType());
        if (templateId == null || templateId.trim().isEmpty()) {
            log.warn("通知类型 {} 未配置对应的微信模板 ID，跳过发送。", event.getNotifyType());
            return;
        }

        Map<String, String> oaParams = mapParamsForOa(event.getNotifyType(), event.getParams());

        for (String openId : openIds) {
            try {
                wechatMpUtils.sendTemplateMsg(openId, templateId, event.getJumpUrl(), oaParams);
            } catch (Exception e) {
                log.error("给用户 {} 发送微信模板消息失败, 继续发送下一位. Error: {}", openId, e.getMessage());
            }
        }
    }

    /**
     * 将小程序订阅消息参数映射为公众号模板消息参数。
     * 小程序和公众号使用不同的模板，字段名可能不同。
     */
    private Map<String, String> mapParamsForOa(WechatNotifyType type, Map<String, String> miniParams) {
        Map<String, String> oaParams = new HashMap<>();
        if (miniParams == null) {
            return oaParams;
        }

        if (type == WechatNotifyType.AUDIT_RESULT) {
            oaParams.put("thing1", miniParams.get("thing1"));
            oaParams.put("phrase2", miniParams.get("phrase2"));
            oaParams.put("thing3", miniParams.get("thing3"));
            oaParams.put("time4", miniParams.get("time3"));
        } else if (type == WechatNotifyType.PLATFORM_ANNOUNCEMENT) {
            oaParams.put("thing1", miniParams.get("thing1"));
            oaParams.put("thing2", miniParams.get("phrase2"));
            oaParams.put("time3", miniParams.get("time3"));
        }

        return oaParams;
    }

    private String getTemplateId(WechatNotifyType type) {
        if (type == WechatNotifyType.AUDIT_RESULT) {
            return wechatOfficialProperties.getAuditTemplateId();
        } else if (type == WechatNotifyType.PLATFORM_ANNOUNCEMENT) {
            return wechatOfficialProperties.getAnnouncementTemplateId();
        }
        return null;
    }
}