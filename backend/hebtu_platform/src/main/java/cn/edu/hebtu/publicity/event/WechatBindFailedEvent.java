package cn.edu.hebtu.publicity.event;

import org.springframework.context.ApplicationEvent;

public class WechatBindFailedEvent extends ApplicationEvent {
    private final String sceneId;
    private final String errorMessage;

    public WechatBindFailedEvent(Object source, String sceneId, String errorMessage) {
        super(source);
        this.sceneId = sceneId;
        this.errorMessage = errorMessage;
    }

    public String getSceneId() {
        return sceneId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
