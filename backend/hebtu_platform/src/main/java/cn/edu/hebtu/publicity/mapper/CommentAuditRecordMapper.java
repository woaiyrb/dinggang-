package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.CommentAuditRecord;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评论审核记录表的数据访问接口。
 */
@Mapper
public interface CommentAuditRecordMapper {

    /**
     * 插入一条评论审核记录。
     */
    @Insert("""
            INSERT INTO bus_comment_audit_record (
                comment_id,
                auditor_id,
                from_status,
                to_status,
                audit_comment
            ) VALUES (
                #{commentId},
                #{auditorId},
                #{fromStatus},
                #{toStatus},
                #{auditComment}
            )
            """)
    int insert(CommentAuditRecord record);
}
