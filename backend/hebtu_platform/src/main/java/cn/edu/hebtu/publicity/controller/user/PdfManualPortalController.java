package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.controller.PdfHttpResponse;
import cn.edu.hebtu.publicity.entity.dto.CommentCreateRequest;
import cn.edu.hebtu.publicity.entity.dto.PdfManualRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualCommentVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPdfManualCommentService;
import cn.edu.hebtu.publicity.service.IPdfManualService;
import lombok.Generated;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping({"/user"})
public class PdfManualPortalController {
   private final IPdfManualService pdfManualService;
   private final IPdfManualCommentService pdfManualCommentService;

   @GetMapping({"/pdf-manuals"})
   public Result<PageVO<PdfManualVO>> pageManuals(@RequestParam(value = "team_id",required = false) Long teamId, @RequestParam(value = "status",required = false) Integer status, @RequestParam(value = "keyword",required = false) String keyword, @RequestParam(value = "sort",required = false) String sort, @RequestParam(value = "page_no",required = false) Integer pageNo, @RequestParam(value = "page_size",required = false) Integer pageSize) {
      return Result.<PageVO<PdfManualVO>>success(this.pdfManualService.pageManuals(pageNo, pageSize, keyword, teamId, status, sort));
   }

   @GetMapping({"/pdf-manuals/mine"})
   public Result<PageVO<PdfManualVO>> pageMyManuals(@RequestParam(value = "status",required = false) Integer status, @RequestParam(value = "page_no",required = false) Integer pageNo, @RequestParam(value = "page_size",required = false) Integer pageSize) {
      Long userId = UserContext.requireCurrentUser().getUserId();
      return Result.<PageVO<PdfManualVO>>success(this.pdfManualService.pageMine(userId, pageNo, pageSize, status));
   }

   @GetMapping({"/pdf-manuals/{manual_id}"})
   public Result<PdfManualVO> getManual(@PathVariable("manual_id") Long manualId) {
      return Result.<PdfManualVO>success(this.pdfManualService.getPublishedManual(manualId));
   }

   @PostMapping({"/pdf-manuals/{manual_id}/view"})
   public Result<Void> recordView(@PathVariable("manual_id") Long manualId) {
      this.pdfManualService.recordView(manualId);
      return Result.success();
   }

   @PostMapping({"/pdf-manuals/{manual_id}/like"})
   public Result<Void> likeManual(@PathVariable("manual_id") Long manualId) {
      Long userId = UserContext.requireCurrentUser().getUserId();
      this.pdfManualService.likeManual(manualId, userId);
      return Result.success();
   }

   @DeleteMapping({"/pdf-manuals/{manual_id}/like"})
   public Result<Void> unlikeManual(@PathVariable("manual_id") Long manualId) {
      Long userId = UserContext.requireCurrentUser().getUserId();
      this.pdfManualService.unlikeManual(manualId, userId);
      return Result.success();
   }

   @PostMapping({"/pdf-manuals/{manual_id}/share"})
   public Result<Void> shareManual(@PathVariable("manual_id") Long manualId) {
      this.pdfManualService.shareManual(manualId);
      return Result.success();
   }

   @GetMapping({"/pdf-manuals/{manual_id}/comments"})
   public Result<PageVO<PdfManualCommentVO>> listComments(@PathVariable("manual_id") Long manualId, @RequestParam(value = "page_no",required = false) Integer pageNo, @RequestParam(value = "page_size",required = false) Integer pageSize) {
      return Result.<PageVO<PdfManualCommentVO>>success(this.pdfManualCommentService.listComments(manualId, pageNo, pageSize));
   }

   @PostMapping({"/pdf-manuals/{manual_id}/comments"})
   public Result<IdResponseVO> createComment(@PathVariable("manual_id") Long manualId, @RequestBody CommentCreateRequest request) {
      Long userId = UserContext.requireCurrentUser().getUserId();
      Long commentId = this.pdfManualCommentService.createComment(manualId, userId, request);
      return Result.<IdResponseVO>success(new IdResponseVO(commentId));
   }

   @GetMapping(
      value = {"/pdf-manuals/{manual_id}/preview"},
      produces = {"application/pdf"}
   )
   public ResponseEntity<Resource> previewManual(@PathVariable("manual_id") Long manualId) {
      IPdfManualService.PdfManualFile file = this.pdfManualService.getManualFile(manualId);
      return PdfHttpResponse.inline(file);
   }

   @GetMapping({"/pdf-manuals/stats"})
   public Result<?> stats() {
      return Result.success(this.pdfManualService.stats());
   }

   @PostMapping(
      value = {"/pdf-manuals"},
      consumes = {"multipart/form-data"}
   )
   public Result<IdResponseVO> uploadAndCreate(@RequestParam("file") MultipartFile file, @RequestParam(value = "cover",required = false) MultipartFile cover, @ModelAttribute PdfManualRequest request) {
      return Result.<IdResponseVO>success(this.pdfManualService.createFromUpload(file, cover, request));
   }

   @PatchMapping({"/pdf-manuals/{manual_id}"})
   public Result<Void> updateManual(@PathVariable("manual_id") Long manualId, @RequestBody PdfManualRequest request) {
      this.pdfManualService.updateFromUser(manualId, request);
      return Result.success();
   }

   @DeleteMapping({"/pdf-manuals/{manual_id}"})
   public Result<Void> deleteManual(@PathVariable("manual_id") Long manualId) {
      this.pdfManualService.deleteFromUser(manualId);
      return Result.success();
   }

   @GetMapping({"/teams/{team_id}/pdf-manuals"})
   public Result<PageVO<PdfManualVO>> pageTeamManuals(@PathVariable("team_id") Long teamId, @RequestParam(value = "keyword",required = false) String keyword, @RequestParam(value = "sort",required = false) String sort, @RequestParam(value = "page_no",required = false) Integer pageNo, @RequestParam(value = "page_size",required = false) Integer pageSize) {
      return Result.<PageVO<PdfManualVO>>success(this.pdfManualService.pagePublishedByTeam(teamId, pageNo, pageSize, keyword, sort));
   }

   @Generated
   public PdfManualPortalController(final IPdfManualService pdfManualService, final IPdfManualCommentService pdfManualCommentService) {
      this.pdfManualService = pdfManualService;
      this.pdfManualCommentService = pdfManualCommentService;
   }
}
