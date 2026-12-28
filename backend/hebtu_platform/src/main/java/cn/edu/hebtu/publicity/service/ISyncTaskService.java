package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.SyncTaskVO;

/**
 * 外部同步任务服务接口。
 */
public interface ISyncTaskService {

    /**
     * 分页查询同步任务。
     */
    PageVO<SyncTaskVO> listSyncTasks(Integer pageNo, Integer pageSize, Integer status);

    /**
     * 查询同步任务详情。
     */
    SyncTaskVO getSyncTask(Long taskId);

    /**
     * 重试失败的同步任务。
     */
    void retrySyncTask(Long taskId);
}