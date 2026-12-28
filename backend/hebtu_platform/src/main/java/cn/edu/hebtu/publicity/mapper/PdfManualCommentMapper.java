package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.PdfManualComment;
import cn.edu.hebtu.publicity.entity.vo.PdfManualCommentVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PdfManualCommentMapper {

    @Select("""
        SELECT
            c.id,
            c.manual_id AS manualId,
            c.user_id AS userId,
            COALESCE(u.nickname, u.username) AS userName,
            u.avatar_url AS avatarUrl,
            c.content,
            c.like_count AS likeCount,
            c.gmt_create AS gmtCreate
        FROM bus_pdf_manual_comment c
        LEFT JOIN sys_user u ON c.user_id = u.id
        WHERE c.manual_id = #{manualId}
          AND c.status = 1
        ORDER BY c.gmt_create DESC, c.id DESC
        LIMIT #{offset}, #{pageSize}
        """)
    List<PdfManualCommentVO> selectPage(
        @Param("manualId") Long manualId,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        SELECT COUNT(1)
        FROM bus_pdf_manual_comment
        WHERE manual_id = #{manualId}
          AND status = 1
        """)
    long countPage(@Param("manualId") Long manualId);

    @Insert("""
        INSERT INTO bus_pdf_manual_comment (
            manual_id, user_id, content, status, like_count
        ) VALUES (
            #{comment.manualId}, #{comment.userId}, #{comment.content}, #{comment.status}, #{comment.likeCount}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "comment.id")
    int insert(@Param("comment") PdfManualComment comment);
}

