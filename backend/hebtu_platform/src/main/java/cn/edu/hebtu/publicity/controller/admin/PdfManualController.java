package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.controller.PdfHttpResponse;
import cn.edu.hebtu.publicity.entity.dto.PdfManualRequest;
import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualStatsVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPdfManualService;
import lombok.Generated;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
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

@RestController
@RequestMapping({"/admin/pdf-manuals"})
public class PdfManualController {
   private final IPdfManualService pdfManualService;

   @GetMapping
   public Result<PageVO<PdfManualVO>> pageManuals(@RequestParam(value = "page_no",required = false) Integer pageNo, @RequestParam(value = "page_size",required = false) Integer pageSize, @RequestParam(value = "keyword",required = false) String keyword, @RequestParam(value = "team_id",required = false) Long teamId, @RequestParam(value = "status",required = false) Integer status, @RequestParam(value = "sort",required = false) String sort) {
      return Result.<PageVO<PdfManualVO>>success(this.pdfManualService.pageManuals(pageNo, pageSize, keyword, teamId, status, sort));
   }

   @GetMapping({"/stats"})
   public Result<PdfManualStatsVO> stats() {
      return Result.<PdfManualStatsVO>success(this.pdfManualService.stats());
   }

   @GetMapping({"/{manual_id}"})
   public Result<PdfManualVO> getManual(@PathVariable("manual_id") Long manualId) {
      return Result.<PdfManualVO>success(this.pdfManualService.getManual(manualId));
   }

   @GetMapping(
      value = {"/{manual_id}/preview"},
      produces = {"application/pdf"}
   )
   public ResponseEntity<Resource> previewManual(@PathVariable("manual_id") Long manualId) {
      IPdfManualService.PdfManualFile file = this.pdfManualService.getManualFile(manualId);
      return PdfHttpResponse.inline(file);
   }

   @PostMapping
   public Result<IdResponseVO> create(@RequestBody PdfManualRequest request) {
      return Result.<IdResponseVO>success(this.pdfManualService.create(request));
   }

   @PatchMapping({"/{manual_id}"})
   public Result<Void> update(@PathVariable("manual_id") Long manualId, @RequestBody PdfManualRequest request) {
      this.pdfManualService.update(manualId, request);
      return Result.success();
   }

   @PutMapping({"/sort"})
   public Result<Void> sort(@RequestBody SortRequest request) {
      this.pdfManualService.sort(request);
      return Result.success();
   }

   @DeleteMapping({"/{manual_id}"})
   public Result<Void> delete(@PathVariable("manual_id") Long manualId) {
      this.pdfManualService.delete(manualId);
      return Result.success();
   }

   @Generated
   public PdfManualController(final IPdfManualService pdfManualService) {
      this.pdfManualService = pdfManualService;
   }
}
