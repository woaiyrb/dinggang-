package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.AuthDTO;
import cn.edu.hebtu.publicity.entity.enums.AuthClientType;
import cn.edu.hebtu.publicity.entity.vo.LoginResponseVO;
import cn.edu.hebtu.publicity.entity.vo.LoginUserVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IAuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController("adminAuthController")
@RequestMapping("/admin/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

    private final IAuthService authService;

    @PostMapping("/login")
    public Result<LoginResponseVO> login(@RequestBody AuthDTO authDTO) {
        return Result.success(authService.login(authDTO, AuthClientType.ADMIN_WEB));
    }

    @GetMapping("/me")
    public Result<LoginUserVO> me() {
        return Result.success(authService.me(AuthClientType.ADMIN_WEB));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.success();
    }
}
