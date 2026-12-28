package cn.edu.hebtu.publicity.security;

import cn.edu.hebtu.publicity.config.JwtProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.RevokedSessionMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.crypto.Mac;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SessionSecurityService {
   private static final String CREDENTIAL_TAG = "credential_tag";
   private static final String CREDENTIAL_DOMAIN = "publicity:credential-tag:v1\u0000";
   private static final long PARSER_GRACE_MILLIS;
   private final AuthMapper authMapper;
   private final JwtProperties jwtProperties;
   private final RevokedSessionMapper revokedSessionMapper;

   public String issueToken(AuthUserPO user, Duration ttl) {
      if (user != null && user.getId() != null && user.getId() > 0L && StringUtils.hasText(user.getPassword())) {
         Map<String, Object> claims = new HashMap();
         claims.put("user_id", user.getId());
         putText(claims, "username", user.getUsername());
         putText(claims, "role_code", user.getRoleCode());
         if (user.getTeamId() != null) {
            claims.put("team_id", user.getTeamId());
         }

         if (user.getRegionId() != null) {
            claims.put("region_id", user.getRegionId());
         }

         claims.put("jti", UUID.randomUUID().toString());
         claims.put("credential_tag", Base64.getUrlEncoder().withoutPadding().encodeToString(this.credentialTag(user.getId(), user.getPassword())));
         return JwtUtil.createToken(this.jwtProperties.getSecret(), user.getUsername(), claims, ttl);
      } else {
         throw unauthorized();
      }
   }

   public CurrentUser authenticate(String token) {
      SessionClaims session = this.parseSession(token);
      AuthUserPO current = this.authMapper.selectAuthUserById(session.userId());
      if (current == null) {
         throw unauthorized();
      } else if (!Integer.valueOf(1).equals(current.getUserStatus())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用");
      } else if (!Integer.valueOf(1).equals(current.getRoleStatus())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "账号角色不可用");
      } else if (StringUtils.hasText(current.getPassword()) && MessageDigest.isEqual(session.credentialTag(), this.credentialTag(session.userId(), current.getPassword()))) {
         if (this.revokedSessionMapper.isRevoked(revocationDigest(session.userId(), session.jti()))) {
            throw unauthorized();
         } else {
            return CurrentUser.builder().userId(current.getId()).username(current.getUsername()).roleCode(current.getRoleCode()).teamId(current.getTeamId()).regionId(current.getRegionId()).token(token).build();
         }
      } else {
         throw unauthorized();
      }
   }

   @Transactional(
      rollbackFor = {Exception.class}
   )
   public void revoke(String token) {
      SessionClaims session = this.parseSession(token);

      long deadline;
      try {
         deadline = Math.addExact(session.expiresAtMillis(), PARSER_GRACE_MILLIS);
      } catch (ArithmeticException var6) {
         throw unauthorized();
      }

      this.revokedSessionMapper.revoke(revocationDigest(session.userId(), session.jti()), session.userId(), deadline);
   }

   private SessionClaims parseSession(String token) {
      try {
         Claims claims = JwtUtil.parseClaims(this.jwtProperties.getSecret(), token);
         Object rawId = claims.get("user_id");
         if ((rawId instanceof Long || rawId instanceof Integer) && ((Number)rawId).longValue() > 0L) {
            Object rawJti = claims.get("jti");
            if (rawJti instanceof String) {
               String jti = (String)rawJti;
               if (jti.length() == 36 && UUID.fromString(jti).toString().equals(jti)) {
                  Object rawTag = claims.get("credential_tag");
                  if (rawTag instanceof String) {
                     String tag = (String)rawTag;
                     if (tag.matches("[A-Za-z0-9_-]{43}")) {
                        byte[] decoded = Base64.getUrlDecoder().decode(tag);
                        if (decoded.length == 32 && Base64.getUrlEncoder().withoutPadding().encodeToString(decoded).equals(tag)) {
                           Object rawExpiry = claims.get("exp");
                           Date expiry = claims.getExpiration();
                           if ((rawExpiry instanceof Long || rawExpiry instanceof Integer) && expiry != null && expiry.getTime() > 0L) {
                              return new SessionClaims(((Number)rawId).longValue(), jti, decoded, expiry.getTime());
                           }

                           throw unauthorized();
                        }

                        throw unauthorized();
                     }
                  }

                  throw unauthorized();
               }
            }

            throw unauthorized();
         } else {
            throw unauthorized();
         }
      } catch (IllegalArgumentException | JwtException var11) {
         throw unauthorized();
      }
   }

   private byte[] credentialTag(Long userId, String passwordSnapshot) {
      try {
         Mac mac = Mac.getInstance("HmacSHA256");
         mac.init(JwtUtil.buildSecretKey(this.jwtProperties.getSecret()));
         return mac.doFinal(("publicity:credential-tag:v1\u0000" + userId + "\u0000" + passwordSnapshot).getBytes(StandardCharsets.UTF_8));
      } catch (GeneralSecurityException var4) {
         throw new IllegalStateException("Session credential verification is unavailable");
      }
   }

   private static String revocationDigest(Long userId, String jti) {
      try {
         return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((userId + "\u0000" + jti).getBytes(StandardCharsets.UTF_8)));
      } catch (GeneralSecurityException var3) {
         throw new IllegalStateException("Session revocation is unavailable");
      }
   }

   private static void putText(Map<String, Object> claims, String name, String value) {
      if (StringUtils.hasText(value)) {
         claims.put(name, value.trim());
      }

   }

   private static BusinessException unauthorized() {
      return new BusinessException(ResultCode.UNAUTHORIZED, "Authorization Token 无效或已过期，请重新登录");
   }

   @Generated
   public SessionSecurityService(final AuthMapper authMapper, final JwtProperties jwtProperties, final RevokedSessionMapper revokedSessionMapper) {
      this.authMapper = authMapper;
      this.jwtProperties = jwtProperties;
      this.revokedSessionMapper = revokedSessionMapper;
   }

   static {
      PARSER_GRACE_MILLIS = TimeUnit.SECONDS.toMillis(60L);
   }

   private static record SessionClaims(Long userId, String jti, byte[] credentialTag, long expiresAtMillis) {
   }
}
