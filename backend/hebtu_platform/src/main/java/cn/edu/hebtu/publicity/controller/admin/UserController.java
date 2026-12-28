package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.RoleIdsRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.dto.UserRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端用户接口。
 */
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@Validated
public class UserController {

    private final IUserService userService;

    @GetMapping
    public Result<PageVO<UserVO>> pageUsers(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "team_id", required = false) Long teamId,
        @RequestParam(value = "role_code", required = false) String roleCode,
        @RequestParam(value = "status", required = false) Integer status
    ) {
        return Result.success(userService.pageUsers(pageNo, pageSize, keyword, teamId, roleCode, status));
    }

    @PostMapping
    public Result<IdResponseVO> createUser(@RequestBody UserRequest request) {
        return Result.success(new IdResponseVO(userService.createUser(request)));
    }

    @GetMapping("/{user_id}")
    public Result<UserVO> getUser(@PathVariable("user_id") Long userId) {
        return Result.success(userService.getUser(userId));
    }

    @PatchMapping("/{user_id}")
    public Result<Void> updateUser(
        @PathVariable("user_id") Long userId,
        @RequestBody UserRequest request
    ) {
        userService.updateUser(userId, request);
        return Result.success();
    }

    @PostMapping("/{user_id}/update")
    public Result<Void> updateUserViaPost(
        @PathVariable("user_id") Long userId,
        @RequestBody UserRequest request
    ) {
        return updateUser(userId, request);
    }

    @PatchMapping("/{user_id}/status")
    public Result<Void> updateStatus(
        @PathVariable("user_id") Long userId,
        @RequestBody StatusRequest request
    ) {
        userService.updateStatus(userId, request);
        return Result.success();
    }

    @PostMapping("/{user_id}/status/update")
    public Result<Void> updateStatusViaPost(
        @PathVariable("user_id") Long userId,
        @RequestBody StatusRequest request
    ) {
        return updateStatus(userId, request);
    }

    @PutMapping("/{user_id}/roles")
    public Result<Void> bindRoles(
        @PathVariable("user_id") Long userId,
        @RequestBody RoleIdsRequest request
    ) {
        userService.bindRoles(userId, request);
        return Result.success();
    }

    @PostMapping("/{user_id}/roles/update")
    public Result<Void> bindRolesViaPost(
        @PathVariable("user_id") Long userId,
        @RequestBody RoleIdsRequest request
    ) {
        return bindRoles(userId, request);
    }
}
