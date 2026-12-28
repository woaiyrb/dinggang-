package cn.edu.hebtu.publicity.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 稿件互动数据库操作。
 */
@Mapper
public interface InteractionMapper {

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
     * 查询用户是否已点赞。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_like
            WHERE article_id = #{articleId}
              AND user_id = #{userId}
            """)
    Long countLike(@Param("articleId") Long articleId,
                   @Param("userId") Long userId);

    /**
     * 新增点赞记录。
     */
    @Insert("""
            INSERT INTO bus_like (article_id, user_id)
            VALUES (#{articleId}, #{userId})
            """)
    int insertLike(@Param("articleId") Long articleId,
                   @Param("userId") Long userId);

    /**
     * 删除点赞记录。
     */
    @Delete("""
            DELETE FROM bus_like
            WHERE article_id = #{articleId}
              AND user_id = #{userId}
            """)
    int deleteLike(@Param("articleId") Long articleId,
                   @Param("userId") Long userId);

    /**
     * 查询用户是否已收藏。
     */
    @Select("""
            SELECT COUNT(1)
            FROM bus_favorite
            WHERE article_id = #{articleId}
              AND user_id = #{userId}
            """)
    Long countFavorite(@Param("articleId") Long articleId,
                       @Param("userId") Long userId);

    /**
     * 新增收藏记录。
     */
    @Insert("""
            INSERT INTO bus_favorite (article_id, user_id)
            VALUES (#{articleId}, #{userId})
            """)
    int insertFavorite(@Param("articleId") Long articleId,
                       @Param("userId") Long userId);

    /**
     * 删除收藏记录。
     */
    @Delete("""
            DELETE FROM bus_favorite
            WHERE article_id = #{articleId}
              AND user_id = #{userId}
            """)
    int deleteFavorite(@Param("articleId") Long articleId,
                       @Param("userId") Long userId);

    /**
     * 写入浏览记录。
     */
    @Insert("""
            INSERT INTO bus_article_view_log (
                article_id,
                user_id,
                client_type,
                ip_address,
                user_agent
            ) VALUES (
                #{articleId},
                #{userId},
                #{clientType},
                #{ipAddress},
                #{userAgent}
            )
            """)
    int insertViewLog(@Param("articleId") Long articleId,
                      @Param("userId") Long userId,
                      @Param("clientType") String clientType,
                      @Param("ipAddress") String ipAddress,
                      @Param("userAgent") String userAgent);

    /**
     * 增加稿件点赞数。
     */
    @Update("""
            UPDATE bus_article
            SET like_count = like_count + 1
            WHERE id = #{articleId}
            """)
    int increaseLikeCount(@Param("articleId") Long articleId);

    /**
     * 减少稿件点赞数。
     */
    @Update("""
            UPDATE bus_article
            SET like_count = GREATEST(like_count - 1, 0)
            WHERE id = #{articleId}
            """)
    int decreaseLikeCount(@Param("articleId") Long articleId);

    /**
     * 增加稿件收藏数。
     */
    @Update("""
            UPDATE bus_article
            SET favorite_count = favorite_count + 1
            WHERE id = #{articleId}
            """)
    int increaseFavoriteCount(@Param("articleId") Long articleId);

    /**
     * 减少稿件收藏数。
     */
    @Update("""
            UPDATE bus_article
            SET favorite_count = GREATEST(favorite_count - 1, 0)
            WHERE id = #{articleId}
            """)
    int decreaseFavoriteCount(@Param("articleId") Long articleId);

    /**
     * 增加稿件转发数。
     */
    @Update("""
            UPDATE bus_article
            SET share_count = share_count + 1
            WHERE id = #{articleId}
            """)
    int increaseShareCount(@Param("articleId") Long articleId);

    /**
     * 增加稿件阅读数。
     */
    @Update("""
            UPDATE bus_article
            SET view_count = view_count + 1
            WHERE id = #{articleId}
            """)
    int increaseViewCount(@Param("articleId") Long articleId);
}
