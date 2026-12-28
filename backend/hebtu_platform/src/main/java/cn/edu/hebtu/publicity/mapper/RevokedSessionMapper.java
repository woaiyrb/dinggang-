package cn.edu.hebtu.publicity.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RevokedSessionMapper {
   @Select({"SELECT EXISTS(SELECT 1 FROM sys_revoked_session WHERE session_digest = #{digest})"})
   boolean isRevoked(@Param("digest") String digest);

   @Insert({"INSERT INTO sys_revoked_session (session_digest, user_id, expires_at_ms)\nVALUES (#{digest}, #{userId}, #{expiresAtMs})\nON DUPLICATE KEY UPDATE expires_at_ms = GREATEST(expires_at_ms, #{expiresAtMs})\n"})
   int revoke(@Param("digest") String digest, @Param("userId") Long userId, @Param("expiresAtMs") long expiresAtMs);

   @Delete({"DELETE FROM sys_revoked_session\nWHERE expires_at_ms < #{nowMillis}\nORDER BY expires_at_ms ASC\nLIMIT 500\n"})
   int deleteExpired(@Param("nowMillis") long nowMillis);
}
