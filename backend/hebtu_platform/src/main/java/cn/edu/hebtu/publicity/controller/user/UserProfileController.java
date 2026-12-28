package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.dto.UserProfileUpdateRequest;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端个人资料接口。
 */
@RestController
@RequestMapping("/user/profile")
@RequiredArgsConstructor
public class UserProfileController {

    private final IUserService userService;

    @GetMapping
    public Result<UserVO> profile() {
        return Result.success(userService.getCurrentProfile());
    }

    @GetMapping("/{user_id}")
    public Result<UserVO> publicProfile(@PathVariable("user_id") Long userId) {
        return Result.success(userService.getPublicProfile(userId));
    }

    @PatchMapping
    public Result<Void> updateProfile(@RequestBody UserProfileUpdateRequest request) {
        userService.updateCurrentProfile(request);
        return Result.success();
    }

    @PostMapping("/update")
    public Result<Void> updateProfileViaPost(@RequestBody UserProfileUpdateRequest request) {
        return updateProfile(request);
    }
}
