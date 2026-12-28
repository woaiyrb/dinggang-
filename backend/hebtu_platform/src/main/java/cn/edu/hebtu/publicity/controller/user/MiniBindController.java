package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.event.WechatBindSuccessEvent;
import cn.edu.hebtu.publicity.manager.SseEmitterManager;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IMiniBindService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/user/mini")
@RequiredArgsConstructor
public class MiniBindController {

    private final IMiniBindService miniBindService;
    private final SseEmitterManager sseEmitterManager;

    @GetMapping("/bind-qrcode")
    public Result<Map<String, String>> getBindQrCode() {
        Long userId = UserContext.requireCurrentUser().getUserId();
        Map<String, String> data = miniBindService.generateBindQrCode(userId);
        log.info("========== 小程序扫码绑定 sceneId: {} ==========", data.get("sceneId"));
        return Result.success(data);
    }

    @GetMapping(value = "/bind-stream", produces = "text/event-stream")
    public SseEmitter streamBindStatus(@RequestParam("sceneId") String sceneId) {
        SseEmitter emitter = new SseEmitter(300000L);
        sseEmitterManager.addEmitter(sceneId, emitter);
        return emitter;
    }

    @EventListener
    public void onWechatBindSuccess(WechatBindSuccessEvent event) {
        String sceneId = event.getSceneId();
        SseEmitter emitter = sseEmitterManager.getEmitter(sceneId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event().name("success").data("SUCCESS"));
                emitter.complete();
            } catch (IOException e) {
                log.error("Error sending SSE to sceneId: {}", sceneId, e);
            } finally {
                sseEmitterManager.removeEmitter(sceneId);
            }
        }
    }

    @EventListener
    public void onWechatBindFailed(cn.edu.hebtu.publicity.event.WechatBindFailedEvent event) {
        String sceneId = event.getSceneId();
        SseEmitter emitter = sseEmitterManager.getEmitter(sceneId);
        if (emitter != null) {
            try {
                emitter.send(SseEmitter.event().name("error").data(event.getErrorMessage()));
                emitter.complete();
            } catch (IOException e) {
                log.error("Error sending SSE to sceneId: {}", sceneId, e);
            } finally {
                sseEmitterManager.removeEmitter(sceneId);
            }
        }
    }
}
