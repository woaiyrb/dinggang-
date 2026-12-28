package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialDecisionRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialSummaryVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPracticeMaterialService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/practice-materials")
@RequiredArgsConstructor
public class AdminPracticeMaterialController {
    private final IPracticeMaterialService service;

    @GetMapping
    public Result<PageVO<PracticeMaterialVO>> list(
            @RequestParam(value = "page_no", required = false) Integer pageNo,
            @RequestParam(value = "page_size", required = false) Integer pageSize,
            @RequestParam(value = "kind", required = false) String kind,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "team_id", required = false) Long teamId,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(service.listAdmin(pageNo, pageSize, kind, status, teamId, keyword));
    }

    @GetMapping("/summary")
    public Result<PracticeMaterialSummaryVO> summary(
            @RequestParam(value = "kind", required = false) String kind,
            @RequestParam(value = "team_id", required = false) Long teamId,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.success(service.summarize(kind, teamId, keyword));
    }

    @GetMapping("/{id}")
    public Result<PracticeMaterialVO> detail(@PathVariable("id") Long id) {
        return Result.success(service.getAdmin(id));
    }

    @PatchMapping("/{id}/decision")
    public Result<PracticeMaterialVO> decide(@PathVariable("id") Long id,
            @RequestBody PracticeMaterialDecisionRequest request) {
        return Result.success(service.decide(id, request));
    }

    @PostMapping("/{id}/decision/update")
    public Result<PracticeMaterialVO> decideViaPost(@PathVariable("id") Long id,
            @RequestBody PracticeMaterialDecisionRequest request) {
        return decide(id, request);
    }
}
