package cn.edu.hebtu.publicity.event;

import org.springframework.context.ApplicationEvent;

public class WechatBindSuccessEvent extends ApplicationEvent {
    private final String sceneId;

    public WechatBindSuccessEvent(Object source, String sceneId) {
        super(source);
        this.sceneId = sceneId;
    }

    public String getSceneId() {
        return sceneId;
    }
}
