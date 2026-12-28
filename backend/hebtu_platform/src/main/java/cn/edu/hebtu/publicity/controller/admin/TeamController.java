package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.InstructorRequest;
import cn.edu.hebtu.publicity.entity.dto.TeamRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamImageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import java.util.List;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ITeamService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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
 * 管理端分队接口。
 */
@RestController
@RequestMapping("/admin/teams")
@RequiredArgsConstructor
@Validated
public class TeamController {

    private final ITeamService teamService;

    @GetMapping
    public Result<PageVO<TeamVO>> pageTeams(
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "keyword", required = false) String keyword
    ) {
        return Result.success(teamService.pageTeams(pageNo, pageSize, keyword));
    }

    @PostMapping
    public Result<IdResponseVO> createTeam(@RequestBody TeamRequest request) {
        return Result.success(new IdResponseVO(teamService.createTeam(request)));
    }

    @GetMapping("/{team_id}")
    public Result<TeamVO> getTeam(@PathVariable("team_id") Long teamId) {
        return Result.success(teamService.getTeam(teamId));
    }

    @PatchMapping("/{team_id}")
    public Result<Void> updateTeam(
        @PathVariable("team_id") Long teamId,
        @RequestBody TeamRequest request
    ) {
        teamService.updateTeam(teamId, request);
        return Result.success();
    }

    @PostMapping("/{team_id}/update")
    public Result<Void> updateTeamViaPost(
        @PathVariable("team_id") Long teamId,
        @RequestBody TeamRequest request
    ) {
        return updateTeam(teamId, request);
    }

    @DeleteMapping("/{team_id}")
    public Result<Void> deleteTeam(@PathVariable("team_id") Long teamId) {
        teamService.deleteTeam(teamId);
        return Result.success();
    }

    @PostMapping("/{team_id}/delete")
    public Result<Void> deleteTeamViaPost(@PathVariable("team_id") Long teamId) {
        return deleteTeam(teamId);
    }

    @PutMapping("/{team_id}/instructor")
    public Result<Void> assignInstructor(
        @PathVariable("team_id") Long teamId,
        @RequestBody InstructorRequest request
    ) {
        teamService.assignInstructor(teamId, request);
        return Result.success();
    }

    @PostMapping("/{team_id}/instructor/update")
    public Result<Void> assignInstructorViaPost(
        @PathVariable("team_id") Long teamId,
        @RequestBody InstructorRequest request
    ) {
        return assignInstructor(teamId, request);
    }

    @PutMapping("/{team_id}/featured")
    public Result<Void> updateFeatured(
        @PathVariable("team_id") Long teamId,
        @RequestBody cn.edu.hebtu.publicity.entity.dto.TeamFeaturedRequest request
    ) {
        teamService.updateFeatured(teamId, request);
        return Result.success();
    }

    @PostMapping("/{team_id}/featured/update")
    public Result<Void> updateFeaturedViaPost(
        @PathVariable("team_id") Long teamId,
        @RequestBody cn.edu.hebtu.publicity.entity.dto.TeamFeaturedRequest request
    ) {
        return updateFeatured(teamId, request);
    }

    @GetMapping("/{team_id}/members")
    public Result<PageVO<UserVO>> pageMembers(
        @PathVariable("team_id") Long teamId,
        @RequestParam(value = "page_no", required = false) Integer pageNo,
        @RequestParam(value = "page_size", required = false) Integer pageSize,
        @RequestParam(value = "keyword", required = false) String keyword,
        @RequestParam(value = "role_code", required = false) String roleCode
    ) {
        return Result.success(teamService.pageMembers(teamId, pageNo, pageSize, keyword, roleCode));
    }

    @GetMapping("/{team_id}/images")
    public Result<List<TeamImageVO>> listImages(@PathVariable("team_id") Long teamId) {
        return Result.success(teamService.listTeamImages(teamId));
    }

}
