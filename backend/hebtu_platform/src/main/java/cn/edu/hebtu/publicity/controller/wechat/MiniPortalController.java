package cn.edu.hebtu.publicity.controller.wechat;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserHomeVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ICategoryService;
import cn.edu.hebtu.publicity.service.IFileUploadService;
import cn.edu.hebtu.publicity.service.ITeamService;
import cn.edu.hebtu.publicity.service.IUserHomeService;
import cn.edu.hebtu.publicity.service.IUserService;
import java.util.List;
import java.util.Map;
import lombok.Generated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class MiniPortalController {
   private final ICategoryService categoryService;
   private final IUserHomeService userHomeService;
   private final IUserService userService;
   private final ITeamService teamService;
   private final IFileUploadService fileUploadService;

   @GetMapping({"/mini/categories"})
   public Result<List<CategoryVO>> listCategories() {
      return Result.<List<CategoryVO>>success(this.categoryService.listCategoryOptions());
   }

   @GetMapping({"/mini/home"})
   public Result<UserHomeVO> home(@RequestParam(name = "period",required = false) String period) {
      Long currentUserId = (Long)UserContext.getCurrentUserId().orElse(null);
      return Result.<UserHomeVO>success(this.userHomeService.getHome(currentUserId, period));
   }

   @GetMapping({"/mini/profile"})
   public Result<UserVO> profile() {
      return Result.<UserVO>success(this.userService.getCurrentProfile());
   }

   @PatchMapping({"/mini/profile"})
   public Result<Void> updateProfile(@RequestBody(required = false) Map<String, Object> body) {
      Object avatarUrl = body == null ? null : body.get("avatar_url");
      if (avatarUrl == null && body != null) {
         avatarUrl = body.get("avatarUrl");
      }

      this.userService.updateCurrentAvatar(avatarUrl == null ? null : String.valueOf(avatarUrl));
      return Result.success();
   }

   @GetMapping({"/mini/teams/my"})
   public Result<TeamVO> myTeam() {
      Long teamId = UserContext.requireCurrentUser().getTeamId();
      if (teamId == null) {
         UserVO currentUser = this.userService.getCurrentProfile();
         teamId = currentUser == null ? null : currentUser.getTeamId();
      }

      return teamId != null ? Result.success(this.teamService.getTeam(teamId)) : Result.success(null);
   }

   @GetMapping({"/mini/teams/options"})
   public Result<List<TeamVO>> teamOptions() {
      return Result.<List<TeamVO>>success(this.teamService.listTeamOptions());
   }

   @GetMapping({"/mini/teams/{team_id}/home"})
   public Result<TeamVO> teamHome(@PathVariable("team_id") Long teamId) {
      return Result.<TeamVO>success(this.teamService.getTeam(teamId));
   }

   @GetMapping({"/mini/teams/{team_id}/members"})
   public Result<PageVO<UserVO>> teamMembers(@PathVariable("team_id") Long teamId, @RequestParam(value = "page_no",required = false) Integer pageNo, @RequestParam(value = "page_size",required = false) Integer pageSize) {
      return Result.<PageVO<UserVO>>success(this.teamService.pageMembers(teamId, pageNo, pageSize, (String)null, (String)null));
   }

   @PostMapping(
      value = {"/mini/attachments/upload"},
      consumes = {"multipart/form-data"}
   )
   public Result<FileUploadResponseVO> upload(@RequestParam("file") MultipartFile file) {
      return Result.<FileUploadResponseVO>success(this.fileUploadService.upload(file, "mini-attachment"));
   }

   @PostMapping({"/mini/subscriptions/authorize"})
   public Result<Void> authorizeSubscription(@RequestBody(required = false) Map<String, Object> ignored) {
      return Result.success();
   }

   @Generated
   public MiniPortalController(final ICategoryService categoryService, final IUserHomeService userHomeService, final IUserService userService, final ITeamService teamService, final IFileUploadService fileUploadService) {
      this.categoryService = categoryService;
      this.userHomeService = userHomeService;
      this.userService = userService;
      this.teamService = teamService;
      this.fileUploadService = fileUploadService;
   }
}
