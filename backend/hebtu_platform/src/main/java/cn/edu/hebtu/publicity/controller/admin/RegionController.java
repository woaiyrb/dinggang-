package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.RegionRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.RegionVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IRegionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端区域接口。
 */
@RestController
@RequestMapping("/admin/regions")
@RequiredArgsConstructor
@Validated
public class RegionController {

    private final IRegionService regionService;

    @GetMapping
    public Result<List<RegionVO>> listRegions() {
        return Result.success(regionService.listRegions());
    }

    @PostMapping
    public Result<IdResponseVO> createRegion(@RequestBody RegionRequest request) {
        return Result.success(new IdResponseVO(regionService.createRegion(request)));
    }

    @PatchMapping("/{region_id}")
    public Result<Void> updateRegion(
        @PathVariable("region_id") Long regionId,
        @RequestBody RegionRequest request
    ) {
        regionService.updateRegion(regionId, request);
        return Result.success();
    }

    @DeleteMapping("/{region_id}")
    public Result<Void> deleteRegion(@PathVariable("region_id") Long regionId) {
        regionService.deleteRegion(regionId);
        return Result.success();
    }
}
