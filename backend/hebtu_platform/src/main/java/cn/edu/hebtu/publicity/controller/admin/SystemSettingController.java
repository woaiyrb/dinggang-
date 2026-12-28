package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.SystemSettingVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ISystemSettingService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 后台系统设置接口。
 */
@RestController
@RequestMapping("/admin/settings")
@RequiredArgsConstructor
public class SystemSettingController {

    private final ISystemSettingService systemSettingService;

    @GetMapping
    public Result<List<SystemSettingVO>> listSettings() {
        return Result.success(systemSettingService.listSettings());
    }

    @PatchMapping
    public Result<Void> updateSettings(@RequestBody Map<String, Object> settings) {
        systemSettingService.updateSettings(settings);
        return Result.success();
    }

    @PostMapping("/update")
    public Result<Void> updateSettingsViaPost(@RequestBody Map<String, Object> settings) {
        return updateSettings(settings);
    }
}
