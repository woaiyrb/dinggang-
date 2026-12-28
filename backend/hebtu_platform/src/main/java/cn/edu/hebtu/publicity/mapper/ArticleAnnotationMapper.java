package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.ArticleAnnotation;
import cn.edu.hebtu.publicity.entity.vo.ArticleAnnotationVO;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * Data access for inline article annotations.
 */
@Mapper
public interface ArticleAnnotationMapper {

    @Select("""
            SELECT COUNT(1)
            FROM bus_article
            WHERE id = #{articleId}
              AND status IN (6, 7)
            """)
    Long countPublishedArticle(@Param("articleId") Long articleId);

    @Select("""
            SELECT
                a.id,
                a.article_id AS articleId,
                a.user_id AS userId,
                COALESCE(u.nickname, u.username) AS userName,
                u.avatar_url AS avatarUrl,
                a.quote_text AS quoteText,
                a.content,
                a.anchor_key AS anchorKey,
                a.start_offset AS startOffset,
                a.end_offset AS endOffset,
                a.gmt_create AS gmtCreate
            FROM bus_article_annotation a
            LEFT JOIN sys_user u ON a.user_id = u.id
            WHERE a.article_id = #{articleId}
              AND a.status = 1
            ORDER BY a.gmt_create ASC, a.id ASC
            LIMIT #{offset}, #{pageSize}
            """)
    List<ArticleAnnotationVO> selectPage(@Param("articleId") Long articleId,
                                         @Param("offset") Integer offset,
                                         @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM bus_article_annotation
            WHERE article_id = #{articleId}
              AND status = 1
            """)
    Long selectCount(@Param("articleId") Long articleId);

    @Insert("""
            INSERT INTO bus_article_annotation (
                article_id,
                user_id,
                quote_text,
                content,
                anchor_key,
                start_offset,
                end_offset,
                status
            ) VALUES (
                #{articleId},
                #{userId},
                #{quoteText},
                #{content},
                #{anchorKey},
                #{startOffset},
                #{endOffset},
                #{status}
            )
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(ArticleAnnotation annotation);

    @Select("""
            SELECT
                id,
                article_id AS articleId,
                user_id AS userId,
                quote_text AS quoteText,
                content,
                anchor_key AS anchorKey,
                start_offset AS startOffset,
                end_offset AS endOffset,
                status,
                gmt_create AS gmtCreate,
                gmt_modified AS gmtModified
            FROM bus_article_annotation
            WHERE id = #{annotationId}
            LIMIT 1
            """)
    ArticleAnnotation selectById(@Param("annotationId") Long annotationId);

    @Delete("""
            DELETE FROM bus_article_annotation
            WHERE id = #{annotationId}
            """)
    int deleteById(@Param("annotationId") Long annotationId);
}
