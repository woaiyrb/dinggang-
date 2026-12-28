package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.UserHomeVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IUserHomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端首页聚合接口。
 */
@RestController
@RequestMapping("/user/home")
@RequiredArgsConstructor
public class UserHomeController {

    private final IUserHomeService userHomeService;

    @GetMapping
    public Result<UserHomeVO> getHome(@RequestParam(name = "period", required = false) String period) {
        Long currentUserId = UserContext.getCurrentUserId().orElse(null);
        return Result.success(userHomeService.getHome(currentUserId, period));
    }
}
