package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.Comment;
import cn.edu.hebtu.publicity.entity.vo.CommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 评论主表的数据访问接口。
 */
@Mapper
public interface CommentMapper {

    /**
     * 分页查询后台评论列表，并补充稿件标题和评论用户名称。
     */
    @Select("""
            SELECT
                c.id,
                c.article_id,
                a.title AS article_title,
                c.user_id,
                COALESCE(u.nickname, u.username) AS user_name,
                c.parent_id,
                c.content,
                c.status,
                CASE c.status
                    WHEN 0 THEN '待审'
                    WHEN 1 THEN '展示'
                    WHEN 2 THEN '驳回'
                    ELSE '未知'
                END AS status_text,
                c.like_count,
                c.gmt_create,
                c.gmt_modified
            FROM bus_comment c
            LEFT JOIN bus_article a ON c.article_id = a.id
            LEFT JOIN sys_user u ON c.user_id = u.id
            WHERE (#{status} IS NULL OR c.status = #{status})
              AND (#{articleId} IS NULL OR c.article_id = #{articleId})
              AND (#{userId} IS NULL OR c.user_id = #{userId})
              AND (#{keyword} IS NULL OR c.content LIKE CONCAT('%', #{keyword}, '%'))
            ORDER BY c.gmt_create DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<CommentVO> selectPage(@Param("status") Integer status,
                               @Param("articleId") Long articleId,
                               @Param("userId") Long userId,
                               @Param("keyword") String keyword,
                               @Param("offset") Integer offset,
                               @Param("pageSize") Integer pageSize);

    /**
     * 根据评论 ID 查询评论原始记录。
     */
    @Select("""
            SELECT
                id,
                article_id,
                user_id,
                parent_id,
                content,
                status,
                like_count,
                gmt_create,
                gmt_modified
            FROM bus_comment
            WHERE id = #{id}
            """)
    Comment selectById(@Param("id") Long id);

    /**
     * 更新评论审核状态。
     */
    @Update("""
            UPDATE bus_comment
            SET status = #{status}
            WHERE id = #{id}
            """)
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /**
     * 增加稿件评论数。
     */
    @Update("""
            UPDATE bus_article
            SET comment_count = comment_count + 1
            WHERE id = #{articleId}
            """)
    int increaseArticleCommentCount(@Param("articleId") Long articleId);

    /**
     * 减少稿件评论数。
     */
    @Update("""
            UPDATE bus_article
            SET comment_count = GREATEST(comment_count - 1, 0)
            WHERE id = #{articleId}
            """)
    int decreaseArticleCommentCount(@Param("articleId") Long articleId);

    @org.apache.ibatis.annotations.Delete("DELETE FROM bus_comment WHERE id = #{id}")
    int deleteById(@Param("id") Long id);

    @org.apache.ibatis.annotations.Update("UPDATE bus_comment SET content = #{content} WHERE id = #{id}")
    int updateContent(@Param("id") Long id, @Param("content") String content);

    /**
     * 查询符合筛选条件的评论总数。
     */
    @Select("""
        SELECT COUNT(1)
        FROM bus_comment c
        WHERE (#{status} IS NULL OR c.status = #{status})
          AND (#{articleId} IS NULL OR c.article_id = #{articleId})
          AND (#{userId} IS NULL OR c.user_id = #{userId})
          AND (#{keyword} IS NULL OR c.content LIKE CONCAT('%', #{keyword}, '%'))
        """)
    Long selectCount(@Param("status") Integer status,
                     @Param("articleId") Long articleId,
                     @Param("userId") Long userId,
                     @Param("keyword") String keyword);
}
