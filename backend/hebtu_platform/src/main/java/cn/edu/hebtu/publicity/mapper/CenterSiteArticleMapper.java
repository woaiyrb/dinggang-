package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.CenterSiteArticleVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 中心网站文章发布数据访问。
 */
@Mapper
public interface CenterSiteArticleMapper {

    @Insert("""
            INSERT INTO bus_center_site_article (
                article_id,
                section_id,
                title,
                summary,
                content,
                cover_url,
                author_name,
                team_name,
                category_name,
                publish_url,
                status,
                publisher_id,
                publish_time
            ) VALUES (
                #{articleId},
                #{sectionId},
                #{title},
                #{summary},
                #{content},
                #{coverUrl},
                #{authorName},
                #{teamName},
                #{categoryName},
                #{publishUrl},
                1,
                #{publisherId},
                NOW()
            )
            ON DUPLICATE KEY UPDATE
                title = VALUES(title),
                summary = VALUES(summary),
                content = VALUES(content),
                cover_url = VALUES(cover_url),
                author_name = VALUES(author_name),
                team_name = VALUES(team_name),
                category_name = VALUES(category_name),
                publish_url = VALUES(publish_url),
                status = 1,
                publisher_id = VALUES(publisher_id),
                publish_time = NOW()
            """)
    int upsertPublishedArticle(@Param("articleId") Long articleId,
                               @Param("sectionId") Long sectionId,
                               @Param("title") String title,
                               @Param("summary") String summary,
                               @Param("content") String content,
                               @Param("coverUrl") String coverUrl,
                               @Param("authorName") String authorName,
                               @Param("teamName") String teamName,
                               @Param("categoryName") String categoryName,
                               @Param("publishUrl") String publishUrl,
                               @Param("publisherId") Long publisherId);

    @Select("""
            SELECT
                p.id,
                p.article_id,
                p.section_id,
                p.title,
                p.summary,
                p.content,
                p.cover_url,
                p.author_name,
                p.team_name,
                p.category_name,
                p.publish_url,
                p.status,
                p.publisher_id,
                COALESCE(u.nickname, u.username) AS publisher_name,
                p.publish_time,
                p.gmt_create,
                p.gmt_modified
            FROM bus_center_site_article p
            LEFT JOIN sys_user u ON p.publisher_id = u.id
            WHERE p.status = 1
              AND (#{sectionId} IS NULL OR p.section_id = #{sectionId})
              AND (
                    #{keyword} IS NULL
                    OR p.title LIKE CONCAT('%', #{keyword}, '%')
                    OR p.summary LIKE CONCAT('%', #{keyword}, '%')
                    OR p.content LIKE CONCAT('%', #{keyword}, '%')
                  )
            ORDER BY p.publish_time DESC, p.id DESC
            LIMIT #{offset}, #{pageSize}
            """)
    List<CenterSiteArticleVO> selectPage(@Param("sectionId") Long sectionId,
                                         @Param("keyword") String keyword,
                                         @Param("offset") Integer offset,
                                         @Param("pageSize") Integer pageSize);

    @Select("""
            SELECT COUNT(1)
            FROM bus_center_site_article p
            WHERE p.status = 1
              AND (#{sectionId} IS NULL OR p.section_id = #{sectionId})
              AND (
                    #{keyword} IS NULL
                    OR p.title LIKE CONCAT('%', #{keyword}, '%')
                    OR p.summary LIKE CONCAT('%', #{keyword}, '%')
                    OR p.content LIKE CONCAT('%', #{keyword}, '%')
                  )
            """)
    Long selectCount(@Param("sectionId") Long sectionId, @Param("keyword") String keyword);

    @Select("""
            SELECT
                p.id,
                p.article_id,
                p.section_id,
                p.title,
                p.summary,
                p.content,
                p.cover_url,
                p.author_name,
                p.team_name,
                p.category_name,
                p.publish_url,
                p.status,
                p.publisher_id,
                COALESCE(u.nickname, u.username) AS publisher_name,
                p.publish_time,
                p.gmt_create,
                p.gmt_modified
            FROM bus_center_site_article p
            LEFT JOIN sys_user u ON p.publisher_id = u.id
            WHERE p.id = #{id}
              AND p.status = 1
            """)
    CenterSiteArticleVO selectById(@Param("id") Long id);

    @Select("""
            SELECT
                p.id,
                p.article_id,
                p.section_id,
                p.title,
                p.summary,
                p.content,
                p.cover_url,
                p.author_name,
                p.team_name,
                p.category_name,
                p.publish_url,
                p.status,
                p.publisher_id,
                COALESCE(u.nickname, u.username) AS publisher_name,
                p.publish_time,
                p.gmt_create,
                p.gmt_modified
            FROM bus_center_site_article p
            LEFT JOIN sys_user u ON p.publisher_id = u.id
            WHERE p.section_id = #{sectionId}
              AND p.article_id = #{articleId}
              AND p.status = 1
            """)
    CenterSiteArticleVO selectBySectionAndArticle(@Param("sectionId") Long sectionId,
                                                  @Param("articleId") Long articleId);
}
