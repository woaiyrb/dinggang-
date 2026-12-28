package cn.edu.hebtu.publicity.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Jwts.SIG;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import javax.crypto.SecretKey;
import org.springframework.util.StringUtils;

public final class JwtUtil {
   public static final String USER_ID_CLAIM = "user_id";
   public static final String USERNAME_CLAIM = "username";
   public static final String ROLE_CODE_CLAIM = "role_code";
   public static final String TEAM_ID_CLAIM = "team_id";
   public static final String REGION_ID_CLAIM = "region_id";
   public static final String BEARER_PREFIX = "Bearer ";
   public static final long DEFAULT_CLOCK_SKEW_SECONDS = 60L;
   private static final int HMAC_SHA256_MIN_KEY_BYTES = 32;

   private JwtUtil() {
   }

   public static SecretKey buildSecretKey(String secret) {
      String cleanSecret = requireText(secret, "JWT 密钥不能为空");
      byte[] keyBytes = cleanSecret.getBytes(StandardCharsets.UTF_8);
      validateHmacKeyLength(keyBytes);
      return Keys.hmacShaKeyFor(keyBytes);
   }

   public static SecretKey buildBase64SecretKey(String base64Secret) {
      String cleanSecret = requireText(base64Secret, "JWT Base64 密钥不能为空");
      byte[] keyBytes = (byte[])Decoders.BASE64.decode(cleanSecret);
      validateHmacKeyLength(keyBytes);
      return Keys.hmacShaKeyFor(keyBytes);
   }

   public static String createToken(String secret, Long userId, String username, String roleCode, Long teamId, Duration ttl) {
      return createToken((SecretKey)buildSecretKey(secret), userId, username, roleCode, teamId, (Long)null, ttl);
   }

   public static String createToken(String secret, Long userId, String username, String roleCode, Long teamId, Long regionId, Duration ttl) {
      return createToken(buildSecretKey(secret), userId, username, roleCode, teamId, regionId, ttl);
   }

   public static String createToken(SecretKey secretKey, Long userId, String username, String roleCode, Long teamId, Duration ttl) {
      return createToken((SecretKey)secretKey, userId, username, roleCode, teamId, (Long)null, ttl);
   }

   public static String createToken(SecretKey secretKey, Long userId, String username, String roleCode, Long teamId, Long regionId, Duration ttl) {
      Map<String, Object> claims = new HashMap();
      putIfNotNull(claims, "user_id", userId);
      putIfHasText(claims, "username", username);
      putIfHasText(claims, "role_code", roleCode);
      putIfNotNull(claims, "team_id", teamId);
      putIfNotNull(claims, "region_id", regionId);
      return createToken(secretKey, username, claims, ttl);
   }

   public static String createToken(String secret, String subject, Map<String, Object> claims, Duration ttl) {
      return createToken(buildSecretKey(secret), subject, claims, ttl);
   }

   public static String createToken(SecretKey secretKey, String subject, Map<String, Object> claims, Duration ttl) {
      Objects.requireNonNull(secretKey, "JWT SecretKey 不能为空");
      requirePositiveTtl(ttl);
      Instant now = Instant.now();
      Map<String, Object> safeClaims = claims == null ? Collections.emptyMap() : new HashMap<>(claims);
      JwtBuilder builder = Jwts.builder().claims(safeClaims).issuedAt(Date.from(now)).expiration(Date.from(now.plus(ttl))).signWith(secretKey, SIG.HS256);
      if (StringUtils.hasText(subject)) {
         builder.subject(subject.trim());
      }

      return builder.compact();
   }

   public static Claims parseClaims(String secret, String token) {
      return parseClaims(buildSecretKey(secret), token);
   }

   public static Claims parseClaims(SecretKey secretKey, String token) {
      return parseClaims(secretKey, token, 60L);
   }

   public static Claims parseClaims(SecretKey secretKey, String token, long clockSkewSeconds) {
      Objects.requireNonNull(secretKey, "JWT SecretKey 不能为空");
      String cleanToken = requireText(token, "JWT Token 不能为空");
      return (Claims)Jwts.parser().verifyWith(secretKey).clockSkewSeconds(Math.max(clockSkewSeconds, 0L)).build().parseSignedClaims(cleanToken).getPayload();
   }

   public static boolean validateToken(String secret, String token) {
      return validateToken(buildSecretKey(secret), token);
   }

   public static boolean validateToken(SecretKey secretKey, String token) {
      try {
         parseClaims(secretKey, token);
         return true;
      } catch (IllegalArgumentException | JwtException var3) {
         return false;
      }
   }

   public static String getSubject(String secret, String token) {
      return parseClaims(secret, token).getSubject();
   }

   public static String getUsername(String secret, String token) {
      return (String)parseClaims(secret, token).get("username", String.class);
   }

   public static String getRoleCode(String secret, String token) {
      return (String)parseClaims(secret, token).get("role_code", String.class);
   }

   public static Long getUserId(String secret, String token) {
      return getLongClaim(parseClaims(secret, token), "user_id");
   }

   public static Long getTeamId(String secret, String token) {
      return getLongClaim(parseClaims(secret, token), "team_id");
   }

   public static Long getRegionId(String secret, String token) {
      return getLongClaim(parseClaims(secret, token), "region_id");
   }

   public static <T> T getClaim(String secret, String token, String claimName, Class<T> requiredType) {
      return (T)parseClaims(secret, token).get(claimName, requiredType);
   }

   public static String resolveBearerToken(String authorization) {
      if (!StringUtils.hasText(authorization)) {
         return null;
      } else {
         String cleanAuthorization = authorization.trim();
         if (!cleanAuthorization.startsWith("Bearer ")) {
            return null;
         } else {
            String token = cleanAuthorization.substring("Bearer ".length()).trim();
            return StringUtils.hasText(token) ? token : null;
         }
      }
   }

   private static void validateHmacKeyLength(byte[] keyBytes) {
      if (keyBytes.length < 32) {
         throw new IllegalArgumentException("JWT HS256 密钥长度不能小于 32 字节");
      }
   }

   private static void requirePositiveTtl(Duration ttl) {
      Objects.requireNonNull(ttl, "JWT 有效期不能为空");
      if (ttl.isZero() || ttl.isNegative()) {
         throw new IllegalArgumentException("JWT 有效期必须大于 0");
      }
   }

   private static String requireText(String value, String message) {
      if (!StringUtils.hasText(value)) {
         throw new IllegalArgumentException(message);
      } else {
         return value.trim();
      }
   }

   private static void putIfNotNull(Map<String, Object> claims, String key, Object value) {
      if (value != null) {
         claims.put(key, value);
      }

   }

   private static void putIfHasText(Map<String, Object> claims, String key, String value) {
      if (StringUtils.hasText(value)) {
         claims.put(key, value.trim());
      }

   }

   public static Long getLongClaim(Claims claims, String claimName) {
      Object value = claims.get(claimName);
      if (value == null) {
         return null;
      } else if (value instanceof Number) {
         Number number = (Number)value;
         return number.longValue();
      } else {
         if (value instanceof String) {
            String text = (String)value;
            if (StringUtils.hasText(text)) {
               return Long.parseLong(text.trim());
            }
         }

         throw new IllegalArgumentException("JWT Claim 类型无法转换为 Long: " + claimName);
      }
   }
}
