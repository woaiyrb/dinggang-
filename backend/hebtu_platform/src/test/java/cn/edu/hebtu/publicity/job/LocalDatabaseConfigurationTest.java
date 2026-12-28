package cn.edu.hebtu.publicity.job;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Configuration;

/** Exercises the actual Spring imports with independent JVM working directories, without a datasource. */
class LocalDatabaseConfigurationTest {
    private static final String FILE_PASSWORD = "configuration-fixture-password";
    private static final String OVERRIDE_PASSWORD = "configuration-override-password";

    @TempDir
    Path temporaryDirectory;

    @Test
    void loadsSameModulePasswordFromWorkspaceBackendAndModuleWorkingDirectories() throws Exception {
        Path workspace = fixture();
        for (Path cwd : List.of(workspace, workspace.resolve("backend"), workspace.resolve("backend/hebtu_platform"))) {
            probe(cwd, "file", Map.of());
        }
    }

    @Test
    void explicitAbsoluteConfigOverridesDiscoveredCandidateFile() throws Exception {
        Path workspace = fixture();
        Path override = temporaryDirectory.resolve("单独配置.properties");
        writePassword(override, OVERRIDE_PASSWORD);
        probe(workspace, "override", Map.of("LOCAL_DB_CONFIG", override.toAbsolutePath().toString().replace('\\', '/')));
    }

    @Test
    void databasePasswordEnvironmentVariableOverridesLocalFile() throws Exception {
        Path workspace = fixture();
        probe(workspace.resolve("backend"), "override", Map.of("DB_PASSWORD", OVERRIDE_PASSWORD));
    }

    @Test
    void missingConfigHasNoEmptyFallbackAndRequiredLookupFails() throws Exception {
        Path cwd = Files.createDirectories(temporaryDirectory.resolve("empty workspace"));
        probe(cwd, "missing", Map.of());
    }

    @Test
    void productionPrivateImportsPreserveSettingsAndServerOverridesWin() throws Exception {
        Path cwd = Files.createDirectories(temporaryDirectory.resolve("production"));
        Path config = Files.createDirectories(cwd.resolve("config"));
        Files.writeString(config.resolve("legacy-defaults.properties"),
            "app.sensitive-ai.api-key=legacy-fixture\napp.wechat.official.app-secret=legacy-sdk-fixture\n");
        Files.writeString(config.resolve("production-dev.yaml"),
            "jwt:\n  secret: private-fixture\napp:\n  wechat:\n    official:\n      app-secret: private-sdk-fixture\n");
        Path server = config.resolve("server.properties");
        Files.writeString(server, "spring.datasource.password=" + FILE_PASSWORD
            + "\njwt.secret=server-fixture\nserver.port=18080\n");
        probe(cwd, "production", Map.of("SPRING_CONFIG_ADDITIONAL_LOCATION", server.toUri().toString()));
    }

    private Path fixture() throws Exception {
        Path workspace = Files.createDirectories(temporaryDirectory.resolve("中文项目 workspace"));
        Path module = Files.createDirectories(workspace.resolve("backend/hebtu_platform"));
        writePassword(module.resolve(".local/database.properties"), FILE_PASSWORD);
        return workspace;
    }

    private void writePassword(Path path, String value) throws Exception {
        Files.createDirectories(path.getParent());
        Files.writeString(path, "local.db.password=" + value + "\n", StandardCharsets.UTF_8);
    }

    private void probe(Path cwd, String mode, Map<String, String> testEnvironment) throws Exception {
        String originalClasspath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        String manifestClasspath = Arrays.stream(originalClasspath.split(java.util.regex.Pattern.quote(File.pathSeparator)))
            .map(entry -> Path.of(entry).toAbsolutePath().normalize().toUri().toASCIIString())
            .collect(Collectors.joining(" "));
        Path classpathJar = Files.createTempFile(temporaryDirectory, "config-probe-classpath-", ".jar");
        // Manifest URLs are ASCII: avoid both Windows command length limits and argument-file ACP encoding.
        Manifest manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().put(Attributes.Name.CLASS_PATH, manifestClasspath);
        try (JarOutputStream ignored = new JarOutputStream(Files.newOutputStream(classpathJar), manifest)) {
            // The manifest alone supplies the test classpath; no classes or application data are copied.
        }
        String javaBinary = Path.of(System.getProperty("java.home"), "bin", isWindows() ? "java.exe" : "java").toString();
        Path output = Files.createTempFile(temporaryDirectory, "config-probe-", ".log");
        ProcessBuilder builder = new ProcessBuilder(javaBinary, "-classpath", classpathJar.toAbsolutePath().toString(),
            ConfigProbe.class.getName(), mode);
        builder.directory(cwd.toFile());
        builder.redirectErrorStream(true).redirectOutput(output.toFile());
        builder.environment().keySet().removeIf(LocalDatabaseConfigurationTest::configurationEnvironment);
        builder.environment().putAll(testEnvironment);
        Process process = builder.start();
        boolean finished = process.waitFor(40, TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            process.waitFor(5, TimeUnit.SECONDS);
        }
        assertTrue(finished, "Isolated configuration probe timed out");
        assertEquals(0, process.exitValue(), "Isolated configuration probe failed: " + mode);
        // Do not include child output in assertion messages: configuration values must never enter reports.
        String childOutput = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(childOutput.contains("CONFIG_PROBE_OK"),
            "Isolated configuration probe did not report success");
        if (childOutput.contains("CONFIG_PROBE_BINDER_UNRESOLVED")) {
            System.out.println("Missing-config check: Spring Binder retains an unresolved placeholder; no datasource was created.");
        }
    }

    private static boolean configurationEnvironment(String name) {
        String upper = name.toUpperCase(java.util.Locale.ROOT);
        return upper.startsWith("DB_") || upper.startsWith("LOCAL_DB_") || upper.startsWith("SPRING_")
            || upper.startsWith("JWT_") || upper.startsWith("WECHAT_") || upper.startsWith("SILICONFLOW_")
            || upper.startsWith("LOGGING_") || upper.equals("JAVA_TOOL_OPTIONS") || upper.equals("JDK_JAVA_OPTIONS")
            || upper.equals("_JAVA_OPTIONS") || upper.equals("JAVA_OPTS") || upper.equals("CLASSPATH")
            || upper.equals("DEBUG") || upper.equals("TRACE");
    }

    private static boolean isWindows() {
        return System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT).contains("win");
    }

    @Configuration(proxyBeanMethods = false)
    public static class EmptyConfiguration {}

    public static class ConfigProbe {
        public static void main(String[] args) {
            try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
                System.setProperty("spring.profiles.active", "local");
                new ConfigDataApplicationContextInitializer().initialize(context);
                context.register(EmptyConfiguration.class);
                context.refresh();
                if ("production".equals(args[0])) {
                    var environment = context.getEnvironment();
                    if (!"server-fixture".equals(environment.getProperty("jwt.secret"))
                        || !"18080".equals(environment.getProperty("server.port"))
                        || !"legacy-fixture".equals(environment.getProperty("app.sensitive-ai.api-key"))
                        || !"private-sdk-fixture".equals(environment.getProperty("app.wechat.official.app-secret"))) {
                        throw new IllegalStateException("Private configuration precedence mismatch");
                    }
                }
                boolean missing = "missing".equals(args[0]);
                try {
                    String resolved = context.getEnvironment().getRequiredProperty("spring.datasource.password");
                    String expected = "override".equals(args[0]) ? OVERRIDE_PASSWORD : FILE_PASSWORD;
                    if (missing || !expected.equals(resolved)) {
                        System.err.println("CONFIG_PROBE_FAILED: password resolution");
                        System.exit(2);
                    }
                } catch (IllegalArgumentException exception) {
                    if (!missing || exception.getMessage() == null || !exception.getMessage().contains("local.db.password")) {
                        throw exception;
                    }
                }
                // Inspect actual configuration binding too, without constructing a datasource.
                try {
                    String bound = Binder.get(context.getEnvironment()).bind("spring.datasource.password", String.class).orElse("");
                    String expected = "override".equals(args[0]) ? OVERRIDE_PASSWORD : FILE_PASSWORD;
                    if (missing && bound.contains("${local.db.password}")) {
                        System.out.println("CONFIG_PROBE_BINDER_UNRESOLVED");
                    } else if (missing || !expected.equals(bound)) {
                        System.err.println("CONFIG_PROBE_FAILED: binder resolution");
                        System.exit(2);
                    }
                } catch (IllegalArgumentException exception) {
                    if (!missing) {
                        throw exception;
                    }
                }
                System.out.println("CONFIG_PROBE_OK");
            } catch (Throwable failure) {
                // Never print an exception message/stack trace that could include resolved credentials.
                System.err.println("CONFIG_PROBE_FAILED: " + failure.getClass().getSimpleName());
                System.exit(3);
            }
        }
    }
}
