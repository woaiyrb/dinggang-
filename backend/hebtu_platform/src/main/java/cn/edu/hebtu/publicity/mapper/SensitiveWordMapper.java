package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.SensitiveWord;
import cn.edu.hebtu.publicity.entity.vo.SensitiveWordVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 敏感词库数据访问。
 */
@Mapper
public interface SensitiveWordMapper {

    @Select("""
        <script>
        SELECT id, word, replacement, status
        FROM sys_sensitive_word
        <where>
            AND deleted = 0
            <if test="keyword != null and keyword != ''">
                AND (word LIKE CONCAT('%', #{keyword}, '%')
                    OR replacement LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="status != null">
                AND status = #{status}
            </if>
        </where>
        ORDER BY id ASC
        LIMIT #{offset}, #{pageSize}
        </script>
        """)
    List<SensitiveWordVO> selectPage(
        @Param("keyword") String keyword,
        @Param("status") Integer status,
        @Param("offset") int offset,
        @Param("pageSize") int pageSize
    );

    @Select("""
        <script>
        SELECT COUNT(1)
        FROM sys_sensitive_word
        <where>
            AND deleted = 0
            <if test="keyword != null and keyword != ''">
                AND (word LIKE CONCAT('%', #{keyword}, '%')
                    OR replacement LIKE CONCAT('%', #{keyword}, '%'))
            </if>
            <if test="status != null">
                AND status = #{status}
            </if>
        </where>
        </script>
        """)
    long countPage(@Param("keyword") String keyword, @Param("status") Integer status);

    @Select("""
        SELECT id, word, replacement, status
        FROM sys_sensitive_word
        WHERE id = #{id}
          AND deleted = 0
        LIMIT 1
        """)
    SensitiveWord selectById(@Param("id") Long id);

    @Select("""
        SELECT id, word, replacement, status
        FROM sys_sensitive_word
        WHERE status = 1
          AND deleted = 0
        ORDER BY id ASC
        """)
    List<SensitiveWordVO> selectActiveRules();

    @Select("""
        SELECT COUNT(1)
        FROM sys_sensitive_word
        WHERE word = #{word}
          AND deleted = 0
          AND (#{excludeId} IS NULL OR id <> #{excludeId})
        """)
    int countByWord(@Param("word") String word, @Param("excludeId") Long excludeId);

    @Insert("""
        INSERT INTO sys_sensitive_word (word, replacement, status)
        VALUES (#{sensitiveWord.word}, #{sensitiveWord.replacement}, #{sensitiveWord.status})
        """)
    @Options(useGeneratedKeys = true, keyProperty = "sensitiveWord.id")
    int insert(@Param("sensitiveWord") SensitiveWord sensitiveWord);

    @Update("""
        UPDATE sys_sensitive_word
        SET word = #{sensitiveWord.word},
            replacement = #{sensitiveWord.replacement},
            status = #{sensitiveWord.status}
        WHERE id = #{sensitiveWord.id}
          AND deleted = 0
        """)
    int update(@Param("sensitiveWord") SensitiveWord sensitiveWord);

    @Update("""
        UPDATE sys_sensitive_word
        SET status = #{status}
        WHERE id = #{id}
          AND deleted = 0
        """)
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    @Update("""
        UPDATE sys_sensitive_word
        SET deleted = 1,
            status = 0
        WHERE id = #{id}
          AND deleted = 0
        """)
    int disable(@Param("id") Long id);

    @Update("""
        UPDATE sys_sensitive_word
        SET status = #{status}
        WHERE deleted = 0
        """)
    int updateAllStatus(@Param("status") Integer status);
}
