package cn.edu.hebtu.publicity.listener;

import cn.edu.hebtu.publicity.entity.enums.WechatNotifyType;
import cn.edu.hebtu.publicity.event.WechatNotifyEvent;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.utils.WechatMiniUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MiniSubscribeEventListener {

    private static final String CHANNEL_MINI = "mini";
    private static final String CHANNEL_KEY = "notification.channel";

    private final UserMapper userMapper;
    private final WechatMiniUtils wechatMiniUtils;
    private final SystemSettingMapper systemSettingMapper;

    @Async
    @EventListener
    public void handleWechatNotifyEvent(WechatNotifyEvent event) {
        String channel = systemSettingMapper.selectValueByKey(CHANNEL_KEY);
        if (!CHANNEL_MINI.equals(channel)) {
            return;
        }

        log.info("接收到小程序订阅消息异步通知事件: type={}, receiverIds={}", event.getNotifyType(), event.getReceiverIds());

        List<String> openIds;
        if (event.getNotifyType() == WechatNotifyType.PLATFORM_ANNOUNCEMENT && (event.getReceiverIds() == null || event.getReceiverIds().isEmpty())) {
            openIds = userMapper.selectAllActiveMiniOpenIds();
        } else {
            if (event.getReceiverIds() == null || event.getReceiverIds().isEmpty()) {
                return;
            }
            openIds = userMapper.selectMiniOpenIdsByUserIds(event.getReceiverIds());
        }

        if (openIds == null || openIds.isEmpty()) {
            log.info("未找到符合条件的接收者小程序 openId, 停止发送订阅消息。");
            return;
        }

        for (String openId : openIds) {
            try {
                wechatMiniUtils.sendSubscribeMsg(openId, event.getNotifyType(), event.getJumpUrl(), event.getParams());
            } catch (Exception e) {
                log.error("给用户 {} 发送小程序订阅消息失败, 继续发送下一位. Error: {}", openId, e.getMessage());
            }
        }
    }
}
