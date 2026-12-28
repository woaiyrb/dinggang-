package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.SyncTaskVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.SyncTaskMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ISyncTaskService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 外部同步任务服务实现。
 */
@Service
@RequiredArgsConstructor
public class SyncTaskServiceImpl implements ISyncTaskService {

    private final SyncTaskMapper syncTaskMapper;

    @Override
    public PageVO<SyncTaskVO> listSyncTasks(Integer pageNo, Integer pageSize, Integer status) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : pageSize;
        int offset = (safePageNo - 1) * safePageSize;

        List<SyncTaskVO> items = syncTaskMapper.selectPage(status, offset, safePageSize);
        Long total = syncTaskMapper.selectCount(status);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public SyncTaskVO getSyncTask(Long taskId) {
        if (taskId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "同步任务 ID 不能为空");
        }

        SyncTaskVO task = syncTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "同步任务不存在");
        }

        return task;
    }

    @Override
    @Transactional
    public void retrySyncTask(Long taskId) {
        if (taskId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "同步任务 ID 不能为空");
        }

        SyncTaskVO task = syncTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "同步任务不存在");
        }

        if (task.getStatus() != 2) {
            throw new BusinessException(ResultCode.CONFLICT, "只有失败的同步任务才能重试");
        }

        int updatedRows = syncTaskMapper.retryFailedTask(taskId);
        if (updatedRows == 0) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "同步任务重试失败");
        }
    }
}