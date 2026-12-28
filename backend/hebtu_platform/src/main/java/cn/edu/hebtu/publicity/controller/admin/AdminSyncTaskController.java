package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.SyncTaskVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ISyncTaskService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 后台外部同步任务接口。
 */
@RestController
@RequestMapping("/admin/sync-tasks")
@RequiredArgsConstructor
@Validated
public class AdminSyncTaskController {

    private final ISyncTaskService syncTaskService;

    @GetMapping
    public Result<PageVO<SyncTaskVO>> listSyncTasks(
            @RequestParam(name = "page_no", required = false) Integer pageNo,
            @RequestParam(name = "page_size", required = false) Integer pageSize,
            @RequestParam(name = "status", required = false) Integer status) {
        return Result.success(syncTaskService.listSyncTasks(pageNo, pageSize, status));
    }

    @GetMapping("/{task_id}")
    public Result<SyncTaskVO> getSyncTask(@PathVariable("task_id") Long taskId) {
        return Result.success(syncTaskService.getSyncTask(taskId));
    }

    @PostMapping("/{task_id}/retry")
    public Result<Void> retrySyncTask(@PathVariable("task_id") Long taskId) {
        syncTaskService.retrySyncTask(taskId);
        return Result.success();
    }
}