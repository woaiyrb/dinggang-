package cn.edu.hebtu.publicity.event;

import cn.edu.hebtu.publicity.entity.enums.WechatNotifyType;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Map;
import java.util.Set;

@Getter
public class WechatNotifyEvent extends ApplicationEvent {

    private final WechatNotifyType notifyType;
    private final Set<Long> receiverIds;
    private final Map<String, String> params;
    private final String jumpUrl;

    public WechatNotifyEvent(Object source, WechatNotifyType notifyType, Set<Long> receiverIds, Map<String, String> params, String jumpUrl) {
        super(source);
        this.notifyType = notifyType;
        this.receiverIds = receiverIds;
        this.params = params;
        this.jumpUrl = jumpUrl;
    }
}