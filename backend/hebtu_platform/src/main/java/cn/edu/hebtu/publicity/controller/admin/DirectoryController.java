package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.DirectoryVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IDirectoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端基础字典接口。
 */
@RestController
@RequestMapping("/admin/directories")
@RequiredArgsConstructor
@Validated
public class DirectoryController {

    private final IDirectoryService directoryService;

    @GetMapping
    public Result<DirectoryVO> getDirectories() {
        return Result.success(directoryService.getDirectories());
    }
}
