package cn.edu.hebtu.publicity.utils;

import static org.assertj.core.api.Assertions.assertThat;

import io.jsonwebtoken.Claims;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtUtilTest {

    private static final String SECRET = "hebtu-publicity-platform-jwt-secret-32-bytes";

    @Test
    void createTokenShouldWriteUserClaims() {
        String token = JwtUtil.createToken(
            SECRET,
            1L,
            "admin",
            "SYSTEM_ADMIN",
            null,
            Duration.ofHours(2)
        );

        Claims claims = JwtUtil.parseClaims(SECRET, token);

        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(JwtUtil.getUserId(SECRET, token)).isEqualTo(1L);
        assertThat(JwtUtil.getUsername(SECRET, token)).isEqualTo("admin");
        assertThat(JwtUtil.getRoleCode(SECRET, token)).isEqualTo("SYSTEM_ADMIN");
        assertThat(JwtUtil.getTeamId(SECRET, token)).isNull();
    }

    @Test
    void createTokenShouldSupportCustomClaims() {
        Map<String, Object> claims = new HashMap<>();
        claims.put("permission", "article:save");

        String token = JwtUtil.createToken(SECRET, "student", claims, Duration.ofMinutes(30));

        assertThat(JwtUtil.getSubject(SECRET, token)).isEqualTo("student");
        assertThat(JwtUtil.getClaim(SECRET, token, "permission", String.class))
            .isEqualTo("article:save");
    }

    @Test
    void validateTokenShouldReturnFalseWhenTokenInvalid() {
        assertThat(JwtUtil.validateToken(SECRET, "invalid-token")).isFalse();
    }

    @Test
    void resolveBearerTokenShouldTrimBearerPrefix() {
        assertThat(JwtUtil.resolveBearerToken("Bearer abc.def.ghi"))
            .isEqualTo("abc.def.ghi");
        assertThat(JwtUtil.resolveBearerToken("abc.def.ghi")).isNull();
    }

    @Test
    void shouldSupportBase64SecretKey() {
        SecretKey secretKey = JwtUtil.buildBase64SecretKey(
            "aGVidHUtcHVibGljaXR5LXBsYXRmb3JtLWp3dC1zZWNyZXQtMzItYnl0ZXM="
        );

        String token = JwtUtil.createToken(
            secretKey,
            2L,
            "student",
            "STUDENT",
            10L,
            Duration.ofHours(1)
        );

        assertThat(JwtUtil.parseClaims(secretKey, token).getSubject()).isEqualTo("student");
    }
}
