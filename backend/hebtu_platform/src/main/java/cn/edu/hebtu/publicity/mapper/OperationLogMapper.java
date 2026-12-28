package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.OperationLogVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 操作日志数据访问。
 */
@Mapper
public interface OperationLogMapper {

    @Insert("""
        INSERT INTO sys_operation_log (
            user_id, module, operation, request_method, request_uri,
            ip_address, status, error_message
        ) VALUES (
            #{userId}, #{module}, #{operation}, #{requestMethod}, #{requestUri},
            #{ipAddress}, #{status}, #{errorMessage}
        )
        """)
    int insert(@Param("userId") Long userId,
               @Param("module") String module,
               @Param("operation") String operation,
               @Param("requestMethod") String requestMethod,
               @Param("requestUri") String requestUri,
               @Param("ipAddress") String ipAddress,
               @Param("status") Integer status,
               @Param("errorMessage") String errorMessage);

    @Select("""
        SELECT id,
               user_id AS userId,
               module,
               operation,
               request_method AS requestMethod,
               request_uri AS requestUri,
               ip_address AS ipAddress,
               status,
               error_message AS errorMessage,
               gmt_create AS gmtCreate
        FROM sys_operation_log
        WHERE (#{keyword} IS NULL OR module LIKE CONCAT('%', #{keyword}, '%')
            OR operation LIKE CONCAT('%', #{keyword}, '%')
            OR request_uri LIKE CONCAT('%', #{keyword}, '%'))
        ORDER BY id DESC
        LIMIT #{offset}, #{pageSize}
        """)
    List<OperationLogVO> selectPage(@Param("keyword") String keyword,
                                    @Param("offset") int offset,
                                    @Param("pageSize") int pageSize);

    @Select("""
        SELECT COUNT(1)
        FROM sys_operation_log
        WHERE (#{keyword} IS NULL OR module LIKE CONCAT('%', #{keyword}, '%')
            OR operation LIKE CONCAT('%', #{keyword}, '%')
            OR request_uri LIKE CONCAT('%', #{keyword}, '%'))
        """)
    long countPage(@Param("keyword") String keyword);
}
