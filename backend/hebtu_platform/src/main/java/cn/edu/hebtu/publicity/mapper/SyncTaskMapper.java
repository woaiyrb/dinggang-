package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.SyncTaskVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

/**
 * 外部同步任务数据库操作。
 */
@Mapper
public interface SyncTaskMapper {

    /**
     * 分页查询同步任务列表。
     */
    @Select("""
            SELECT
                t.id,
                t.biz_type,
                t.biz_id,
                t.target_platform,
                t.status,
                CASE t.status
                    WHEN 0 THEN '待处理'
                    WHEN 1 THEN '成功'
                    WHEN 2 THEN '失败'
                    ELSE '未知'
                END AS status_text,
                t.retry_count,
                t.error_message,
                t.operator_id,
                COALESCE(u.nickname, u.username) AS operator_name,
                t.request_payload,
                t.response_body,
                t.external_id,
                t.last_retry_time,
                t.finished_time,
                t.gmt_create,
                t.gmt_modified
            FROM sys_sync_task t
            LEFT JOIN sys_user u ON t.operator_id = u.id
            WHERE (#{status} IS NULL OR t.status = #{status})
            ORDER BY t.gmt_create DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<SyncTaskVO> selectPage(@Param("status") Integer status,
                                @Param("offset") Integer offset,
                                @Param("pageSize") Integer pageSize);

    /**
     * 查询同步任务总数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM sys_sync_task t
            WHERE (#{status} IS NULL OR t.status = #{status})
            """)
    Long selectCount(@Param("status") Integer status);

    /**
     * 查询同步任务详情。
     */
    @Select("""
            SELECT
                t.id,
                t.biz_type,
                t.biz_id,
                t.target_platform,
                t.status,
                CASE t.status
                    WHEN 0 THEN '待处理'
                    WHEN 1 THEN '成功'
                    WHEN 2 THEN '失败'
                    ELSE '未知'
                END AS status_text,
                t.retry_count,
                t.error_message,
                t.operator_id,
                COALESCE(u.nickname, u.username) AS operator_name,
                t.request_payload,
                t.response_body,
                t.external_id,
                t.last_retry_time,
                t.finished_time,
                t.gmt_create,
                t.gmt_modified
            FROM sys_sync_task t
            LEFT JOIN sys_user u ON t.operator_id = u.id
            WHERE t.id = #{taskId}
            """)
    SyncTaskVO selectById(@Param("taskId") Long taskId);

    /**
     * 将失败任务重置为待处理，并增加重试次数。
     */
    @Update("""
            UPDATE sys_sync_task
            SET status = 0,
                retry_count = retry_count + 1,
                error_message = NULL,
                last_retry_time = NOW()
            WHERE id = #{taskId}
              AND status = 2
            """)
    int retryFailedTask(@Param("taskId") Long taskId);
}