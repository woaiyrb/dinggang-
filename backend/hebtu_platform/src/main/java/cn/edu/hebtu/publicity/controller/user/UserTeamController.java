package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.TeamImageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ITeamService;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 用户端分队展示接口。
 */
@RestController
@RequestMapping("/user/teams")
@RequiredArgsConstructor
public class UserTeamController {

    private final ITeamService teamService;

    @GetMapping("/options")
    public Result<List<TeamVO>> listTeamOptions() {
        return Result.success(teamService.listTeamOptions());
    }

    @GetMapping("/my")
    public Result<TeamVO> myTeam() {
        Long teamId = UserContext.requireCurrentUser().getTeamId();
        return Result.success(teamId == null ? null : teamService.getTeam(teamId));
    }

    @GetMapping("/my/images")
    public Result<List<TeamImageVO>> listMyTeamImages() {
        return Result.success(teamService.listMyTeamImages());
    }

    @PostMapping(value = "/my/images", consumes = "multipart/form-data")
    public Result<TeamImageVO> uploadMyTeamImage(@RequestParam("file") MultipartFile file) {
        return Result.success(teamService.uploadMyTeamImage(file));
    }

    @DeleteMapping("/my/images/{image_id}")
    public Result<Void> deleteMyTeamImage(@PathVariable("image_id") Long imageId) {
        teamService.deleteMyTeamImage(imageId);
        return Result.success();
    }

    @PostMapping("/my/images/{image_id}/delete")
    public Result<Void> deleteMyTeamImageViaPost(@PathVariable("image_id") Long imageId) {
        return deleteMyTeamImage(imageId);
    }

    @GetMapping("/my/avatar-permission")
    public Result<Boolean> canManageMyTeamAvatar() {
        return Result.success(teamService.canManageMyTeamAvatar());
    }

    @PostMapping(value = "/my/avatar", consumes = "multipart/form-data")
    public Result<FileUploadResponseVO> uploadMyTeamAvatar(@RequestParam("file") MultipartFile file) {
        Long teamId = UserContext.requireCurrentUser().getTeamId();
        if (teamId == null) {
            return Result.fail(cn.edu.hebtu.publicity.result.ResultCode.BAD_REQUEST, "您尚未加入任何分队");
        }
        return Result.success(teamService.uploadTeamAvatar(teamId, file));
    }

    @GetMapping("/{team_id}/home")
    public Result<TeamVO> teamHome(@PathVariable("team_id") Long teamId) {
        return Result.success(teamService.getPublicTeam(teamId));
    }

    @GetMapping("/{team_id}/images")
    public Result<List<TeamImageVO>> teamImages(@PathVariable("team_id") Long teamId) {
        return Result.success(teamService.listPublicTeamImages(teamId));
    }

    @GetMapping("/{team_id}/members")
    public Result<PageVO<UserVO>> teamMembers(
        @PathVariable("team_id") Long teamId,
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "role_code", required = false) String roleCode
    ) {
        return Result.success(teamService.pagePublicMembers(teamId, pageNo, pageSize, keyword, roleCode));
    }
}
