package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.XiumiSession;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 秀米会话数据访问。
 */
@Mapper
public interface XiumiSessionMapper {

    @Insert("""
        INSERT INTO xiumi_sessions (
            article_id, user_id, session_key, xiumi_id, callback_payload, status
        ) VALUES (
            #{session.articleId}, #{session.userId}, #{session.sessionKey},
            #{session.xiumiId}, #{session.callbackPayload}, #{session.status}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "session.id")
    int insert(@Param("session") XiumiSession session);

    @Select("""
        SELECT id, article_id AS articleId, user_id AS userId, session_key AS sessionKey,
               xiumi_id AS xiumiId, callback_payload AS callbackPayload, status,
               gmt_create AS gmtCreate, gmt_modified AS gmtModified
        FROM xiumi_sessions
        WHERE session_key = #{sessionKey}
        LIMIT 1
        """)
    XiumiSession selectBySessionKey(@Param("sessionKey") String sessionKey);

    @Select("""
        SELECT id, article_id AS articleId, user_id AS userId, session_key AS sessionKey,
               xiumi_id AS xiumiId, callback_payload AS callbackPayload, status,
               gmt_create AS gmtCreate, gmt_modified AS gmtModified
        FROM xiumi_sessions
        WHERE xiumi_id = #{xiumiId}
        LIMIT 1
        """)
    XiumiSession selectByXiumiId(@Param("xiumiId") String xiumiId);

    @Select("""
        SELECT id, article_id AS articleId, user_id AS userId, session_key AS sessionKey,
               xiumi_id AS xiumiId, callback_payload AS callbackPayload, status,
               gmt_create AS gmtCreate, gmt_modified AS gmtModified
        FROM xiumi_sessions
        WHERE article_id = #{articleId}
        LIMIT 1
        """)
    XiumiSession selectByArticleId(@Param("articleId") Long articleId);

    @Update("""
        UPDATE xiumi_sessions
        SET xiumi_id = #{xiumiId},
            callback_payload = #{callbackPayload},
            status = 1
        WHERE id = #{id}
        """)
    int markCallback(
        @Param("id") Long id,
        @Param("xiumiId") String xiumiId,
        @Param("callbackPayload") String callbackPayload
    );

    @Update("""
        UPDATE xiumi_sessions
        SET xiumi_id = #{xiumiId},
            callback_payload = #{callbackPayload},
            status = 2
        WHERE article_id = #{articleId}
        """)
    int markSyncedByArticleId(
        @Param("articleId") Long articleId,
        @Param("xiumiId") String xiumiId,
        @Param("callbackPayload") String callbackPayload
    );
}
