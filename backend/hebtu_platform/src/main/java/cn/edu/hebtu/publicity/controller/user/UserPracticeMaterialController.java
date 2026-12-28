package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IPracticeMaterialService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/user/practice-materials", "/mini/practice-materials"})
@RequiredArgsConstructor
public class UserPracticeMaterialController {
    private final IPracticeMaterialService service;

    @GetMapping("/teams")
    public Result<List<TeamVO>> teams() {
        return Result.success(service.listTeams());
    }

    @PostMapping
    public Result<PracticeMaterialVO> submit(@RequestBody PracticeMaterialRequest request) {
        return Result.success(service.submit(request));
    }

    @GetMapping("/mine")
    public Result<PageVO<PracticeMaterialVO>> mine(
            @RequestParam(value = "page_no", required = false) Integer pageNo,
            @RequestParam(value = "page_size", required = false) Integer pageSize,
            @RequestParam(value = "kind", required = false) String kind,
            @RequestParam(value = "status", required = false) String status) {
        return Result.success(service.listMine(pageNo, pageSize, kind, status));
    }

    @GetMapping("/{id}")
    public Result<PracticeMaterialVO> detail(@PathVariable("id") Long id) {
        return Result.success(service.getMine(id));
    }
}
