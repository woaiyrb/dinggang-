package cn.edu.hebtu.publicity.security;

import cn.edu.hebtu.publicity.config.JwtProperties;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AuthMapper;
import cn.edu.hebtu.publicity.mapper.RevokedSessionMapper;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SessionCompatibilityTest {
    private final AuthMapper accounts = mock(AuthMapper.class);
    private final RevokedSessionMapper revocations = mock(RevokedSessionMapper.class);
    private final JwtProperties properties = new JwtProperties();
    private final AuthUserPO account = new AuthUserPO();
    private final Set<String> revoked = new HashSet<>();
    private SessionSecurityService sessions;

    @BeforeEach
    void setup() {
        properties.setSecret("compatibility-fixture-secret-at-least-32-bytes");
        account.setId(27L);
        account.setUsername("fixture-student");
        account.setPassword("fixture-password-snapshot");
        account.setRoleCode("STUDENT");
        account.setUserStatus(1);
        account.setRoleStatus(1);
        account.setTeamId(3L);
        when(accounts.selectAuthUserById(27L)).thenReturn(account);
        when(revocations.isRevoked(anyString())).thenAnswer(call -> revoked.contains(call.getArgument(0)));
        doAnswer(call -> { revoked.add(call.getArgument(0)); return 1; })
            .when(revocations).revoke(anyString(), eq(27L), anyLong());
        sessions = new SessionSecurityService(accounts, properties, revocations);
    }

    @Test
    void accountChangesAreReflectedAndPasswordResetEndsOldSession() {
        String token = sessions.issueToken(account, Duration.ofHours(1));
        account.setRoleCode("TEACHER");
        account.setTeamId(8L);
        var current = sessions.authenticate(token);
        assertEquals("TEACHER", current.getRoleCode());
        assertEquals(8L, current.getTeamId());
        account.setPassword("changed-fixture-password-snapshot");
        assertEquals(401, assertThrows(BusinessException.class, () -> sessions.authenticate(token)).getCode());
    }

    @Test
    void logoutRemainsEffectiveForANewServiceInstance() {
        String token = sessions.issueToken(account, Duration.ofHours(1));
        sessions.revoke(token);
        var restarted = new SessionSecurityService(accounts, properties, revocations);
        assertEquals(401, assertThrows(BusinessException.class, () -> restarted.authenticate(token)).getCode());
    }

    @Test
    void disabledAccountCannotContinueUsingItsSession() {
        String token = sessions.issueToken(account, Duration.ofHours(1));
        account.setUserStatus(0);
        assertEquals(403, assertThrows(BusinessException.class, () -> sessions.authenticate(token)).getCode());
    }

    /** Loads the exact backed-up production class, while sharing the public mapper contracts. */
    @Test
    @EnabledIfSystemProperty(named = "production.classes", matches = ".+")
    void acceptsProductionSessionsAndProductionAcceptsNewSessions() throws Exception {
        URL url = Path.of(System.getProperty("production.classes")).toUri().toURL();
        String name = SessionSecurityService.class.getName();
        try (var loader = new URLClassLoader(new URL[]{url}, getClass().getClassLoader()) {
            @Override protected Class<?> loadClass(String candidate, boolean resolve) throws ClassNotFoundException {
                if (candidate.equals(name) || candidate.startsWith(name + "$")) {
                    synchronized (getClassLoadingLock(candidate)) {
                        Class<?> result = findLoadedClass(candidate);
                        if (result == null) result = findClass(candidate);
                        if (resolve) resolveClass(result);
                        return result;
                    }
                }
                return super.loadClass(candidate, resolve);
            }
        }) {
            Class<?> legacyType = loader.loadClass(name);
            Object legacy = legacyType.getConstructor(AuthMapper.class, JwtProperties.class, RevokedSessionMapper.class)
                .newInstance(accounts, properties, revocations);
            String oldToken = (String) legacyType.getMethod("issueToken", AuthUserPO.class, Duration.class)
                .invoke(legacy, account, Duration.ofHours(1));
            assertEquals(27L, sessions.authenticate(oldToken).getUserId());
            String newToken = sessions.issueToken(account, Duration.ofHours(1));
            var oldResult = (cn.edu.hebtu.publicity.context.CurrentUser) legacyType.getMethod("authenticate", String.class)
                .invoke(legacy, newToken);
            assertEquals(27L, oldResult.getUserId());
            legacyType.getMethod("revoke", String.class).invoke(legacy, oldToken);
            assertEquals(401, assertThrows(BusinessException.class, () -> sessions.authenticate(oldToken)).getCode());
        }
    }
}
