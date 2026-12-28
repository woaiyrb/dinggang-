package cn.edu.hebtu.publicity.config;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MigrationLayoutTest {
    @Test
    void productionMigrationNumbersArePreservedAndDraftChangeUses53() {
        ClassLoader loader = getClass().getClassLoader();
        assertNotNull(loader.getResource("db/migration/V51__explicit_operation_permissions.sql"));
        assertNotNull(loader.getResource("db/migration/V52__revoked_sessions.sql"));
        assertNotNull(loader.getResource("db/migration/V53__allow_uncategorized_drafts.sql"));
        assertNull(loader.getResource("db/migration/V51__allow_uncategorized_drafts.sql"),
            "Stale migration in build output: rebuild using mvn clean package");
    }
}
