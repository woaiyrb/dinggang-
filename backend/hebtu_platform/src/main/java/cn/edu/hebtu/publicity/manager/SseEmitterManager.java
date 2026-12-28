package cn.edu.hebtu.publicity.manager;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class SseEmitterManager {
    private final Map<String, SseEmitter> emitterMap = new ConcurrentHashMap<>();

    public void addEmitter(String sceneId, SseEmitter emitter) {
        emitterMap.put(sceneId, emitter);
        emitter.onCompletion(() -> emitterMap.remove(sceneId));
        emitter.onTimeout(() -> emitterMap.remove(sceneId));
        emitter.onError(e -> emitterMap.remove(sceneId));
    }

    public SseEmitter getEmitter(String sceneId) {
        return emitterMap.get(sceneId);
    }

    public void removeEmitter(String sceneId) {
        emitterMap.remove(sceneId);
    }
}
