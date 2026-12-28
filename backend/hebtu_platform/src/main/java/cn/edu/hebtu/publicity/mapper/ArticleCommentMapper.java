package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.Comment;
import cn.edu.hebtu.publicity.entity.vo.ArticleCommentVO;
import cn.edu.hebtu.publicity.entity.vo.LatestCommentVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 前台稿件评论数据库操作。
 */
@Mapper
public interface ArticleCommentMapper {

    /**
     * 查询已发布稿件是否存在。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_article
            WHERE id = #{articleId}
              AND status = 7
            """)
    Long countPublishedArticle(@Param("articleId") Long articleId);

    /**
     * 查询已审核展示的评论列表。
     */
    @Select("""
            SELECT
                c.id,
                c.article_id,
                c.user_id,
                COALESCE(u.nickname, u.username) AS user_name,
                u.avatar_url,
                c.parent_id,
                c.content,
                c.like_count,
                c.gmt_create
            FROM bus_comment c
            LEFT JOIN sys_user u ON c.user_id = u.id
            WHERE c.article_id = #{articleId}
              AND c.status = 1
            ORDER BY c.gmt_create DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<ArticleCommentVO> selectPage(@Param("articleId") Long articleId,
                                      @Param("offset") Integer offset,
                                      @Param("pageSize") Integer pageSize);

    /**
     * 查询已审核展示的评论总数。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_comment
            WHERE article_id = #{articleId}
              AND status = 1
            """)
    Long selectCount(@Param("articleId") Long articleId);

    /**
     * 查询全站最近已审核展示的评论。
     */
    @Select("""
            <script>
            SELECT
                c.id,
                c.article_id AS articleId,
                a.title AS articleTitle,
                c.user_id AS userId,
                COALESCE(u.nickname, u.username) AS userName,
                u.avatar_url AS avatarUrl,
                a.team_id AS teamId,
                t.team_name AS teamName,
                c.content,
                c.like_count AS likeCount,
                c.gmt_create AS gmtCreate
            FROM bus_comment c
            INNER JOIN bus_article a ON c.article_id = a.id
            LEFT JOIN sys_user u ON c.user_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            WHERE c.status = 1
              AND a.status = 7
              <if test="keyword != null and keyword != ''">
                AND (
                    c.content LIKE CONCAT('%', #{keyword}, '%')
                    OR a.title LIKE CONCAT('%', #{keyword}, '%')
                    OR COALESCE(u.nickname, u.username) LIKE CONCAT('%', #{keyword}, '%')
                    OR t.team_name LIKE CONCAT('%', #{keyword}, '%')
                )
              </if>
            ORDER BY
              <choose>
                <when test="sort == 'likes'">
                  c.like_count DESC,
                </when>
                <otherwise>
                  c.gmt_create DESC,
                </otherwise>
              </choose>
              c.id DESC
            LIMIT #{offset}, #{pageSize}
            </script>
            """)
    List<LatestCommentVO> selectLatestPage(@Param("keyword") String keyword,
                                           @Param("sort") String sort,
                                           @Param("offset") Integer offset,
                                           @Param("pageSize") Integer pageSize);

    /**
     * 查询全站已审核展示评论总数。
     */
    @Select("""
            <script>
            SELECT COUNT(1)
            FROM bus_comment c
            INNER JOIN bus_article a ON c.article_id = a.id
            LEFT JOIN sys_user u ON c.user_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            WHERE c.status = 1
              AND a.status = 7
              <if test="keyword != null and keyword != ''">
                AND (
                    c.content LIKE CONCAT('%', #{keyword}, '%')
                    OR a.title LIKE CONCAT('%', #{keyword}, '%')
                    OR COALESCE(u.nickname, u.username) LIKE CONCAT('%', #{keyword}, '%')
                    OR t.team_name LIKE CONCAT('%', #{keyword}, '%')
                )
              </if>
            </script>
            """)
    Long selectLatestCount(@Param("keyword") String keyword);

    /**
     * 新增待审核评论。
     */
    @Insert("""
            INSERT INTO bus_comment (
                article_id,
                user_id,
                parent_id,
                content,
                status,
                like_count
            ) VALUES (
                #{articleId},
                #{userId},
                #{parentId},
                #{content},
                #{status},
                #{likeCount}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Comment comment);

    /**
     * 增加稿件评论数。
     */
    @Update("""
            UPDATE bus_article
            SET comment_count = comment_count + 1
            WHERE id = #{articleId}
            """)
    int increaseCommentCount(@Param("articleId") Long articleId);
}
