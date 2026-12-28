package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.entity.dto.AuthDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatBindDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatLoginDTO;
import cn.edu.hebtu.publicity.entity.dto.WechatRegisterDTO;
import cn.edu.hebtu.publicity.entity.enums.AuthClientType;
import cn.edu.hebtu.publicity.entity.vo.LoginResponseVO;
import cn.edu.hebtu.publicity.entity.vo.LoginUserVO;
import cn.edu.hebtu.publicity.entity.vo.MiniWechatLoginVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IAuthService;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 小程序认证接口。
 */
@RestController
@RequestMapping("/mini/auth")
@RequiredArgsConstructor
public class MiniAuthController {

    private final IAuthService authService;

    @PostMapping("/wechat-login")
    public Result<MiniWechatLoginVO> wechatLogin(@RequestBody(required = false) WechatLoginDTO wechatLoginDTO) {
        return Result.success(authService.wechatLogin(wechatLoginDTO));
    }

    @PostMapping("/wechat-bind")
    public Result<MiniWechatLoginVO> wechatBind(@RequestBody(required = false) WechatBindDTO wechatBindDTO) {
        return Result.success(authService.bindWechat(wechatBindDTO));
    }

    @PostMapping("/wechat-bind-current")
    public Result<MiniWechatLoginVO> wechatBindCurrent(@RequestBody(required = false) WechatLoginDTO wechatLoginDTO) {
        return Result.success(authService.bindCurrentWechat(wechatLoginDTO));
    }

    @PostMapping("/wechat-register")
    public Result<MiniWechatLoginVO> wechatRegister(@RequestBody(required = false) WechatRegisterDTO wechatRegisterDTO) {
        return Result.success(authService.registerWechat(wechatRegisterDTO));
    }

    @PostMapping("/wechat-unbind")
    public Result<Void> wechatUnbind() {
        authService.unbindWechat();
        return Result.success();
    }

    @PostMapping("/bind-scan")
    public Result<Void> bindScan(@RequestBody(required = false) Map<String, String> body) {
        if (body == null || !body.containsKey("scene") || !body.containsKey("code")) {
            return Result.fail(cn.edu.hebtu.publicity.result.ResultCode.BAD_REQUEST, "参数不完整");
        }
        String scene = body.get("scene");
        if (scene != null && scene.startsWith("bind_")) {
            String sceneId = scene.substring(5);
            authService.handleScanBind(sceneId, body.get("code"));
        }
        return Result.success();
    }
    // 账号密码登录（dev 模式测试账号用）。⚠️ 上线前评估是否保留此接口，建议加限流或移除。
    @PostMapping("/phone-login")
    public Result<LoginResponseVO> phoneLogin(@RequestBody(required = false) AuthDTO authDTO) {
        return Result.success(authService.login(authDTO, AuthClientType.MINI_APP));
    }

    @PostMapping("/bind-phone")
    public Result<Void> bindPhone(@RequestBody(required = false) Map<String, Object> ignored) {
        return Result.success();
    }

    @GetMapping("/me")
    public Result<LoginUserVO> me() {
        return Result.success(authService.me(AuthClientType.MINI_APP));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }

}
