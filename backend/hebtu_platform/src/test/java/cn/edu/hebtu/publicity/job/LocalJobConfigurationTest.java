package cn.edu.hebtu.publicity.job;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.service.ArticleAiReviewService;
import me.chanjar.weixin.mp.api.WxMpService;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.io.ClassPathResource;

class LocalJobConfigurationTest {
    private final ArticleAiReviewService reviews = mock(ArticleAiReviewService.class);
    private final WxMpService wechat = mock(WxMpService.class);
    private final ArticleMapper articles = mock(ArticleMapper.class);
    private final ApplicationContextRunner context = new ApplicationContextRunner()
        .withUserConfiguration(AiReviewRecoveryRunner.class, WechatStatsSyncJob.class)
        .withBean(ArticleAiReviewService.class, () -> reviews)
        .withBean(WxMpService.class, () -> wechat)
        .withBean(ArticleMapper.class, () -> articles);

    @Test
    void localSwitchesRemoveBothAutomaticJobsWithoutCallingDependencies() {
        context.withPropertyValues("app.jobs.ai-review-recovery-enabled=false", "app.jobs.wechat-stats-sync-enabled=false")
            .run(application -> {
                assertThat(application).hasNotFailed();
                assertThat(application).doesNotHaveBean(AiReviewRecoveryRunner.class);
                assertThat(application).doesNotHaveBean(WechatStatsSyncJob.class);
            });
        verifyNoInteractions(reviews, wechat, articles);
    }

    @Test
    void omittedSwitchesPreserveExistingNonLocalBehavior() {
        context.run(application -> {
            assertThat(application).hasNotFailed();
            assertThat(application).hasSingleBean(AiReviewRecoveryRunner.class);
            assertThat(application).hasSingleBean(WechatStatsSyncJob.class);
        });
        // The isolated context intentionally contains no application startup or scheduler execution.
        verifyNoInteractions(reviews, wechat, articles);
    }

    @Test
    void actualYamlKeepsLocalDefaultsAndDisablesOnlyAutomaticJobs() {
        Properties base = properties("application.yaml");
        Properties local = properties("application-local.yaml");
        assertTrue("${SPRING_PROFILES_ACTIVE:local}".equals(base.getProperty("spring.profiles.active")));
        assertTrue(base.getProperty("spring.datasource.url").startsWith("${DB_URL:jdbc:mysql://127.0.0.1:3306/hebtu_platform?"));
        assertTrue(local.getProperty("spring.datasource.url").startsWith("${DB_URL:jdbc:mysql://127.0.0.1:3306/hebtu_platform?"));
        assertTrue(local.getProperty("spring.config.import").contains("optional:file:${LOCAL_DB_CONFIG:"));
        assertTrue(local.getProperty("spring.config.import").contains("optional:classpath:application-dev.yaml"));
        assertTrue("8080".equals(local.getProperty("server.port")));
        assertTrue("false".equals(local.getProperty("app.jobs.ai-review-recovery-enabled")));
        assertTrue("false".equals(local.getProperty("app.jobs.wechat-stats-sync-enabled")));
        assertTrue(!local.containsKey("app.sensitive-ai.enabled"));
        assertTrue(!local.containsKey("app.official-site.enabled"));
    }

    @Test
    void springLoadsLocalProfileAndDevImportWithoutStartingDatabaseOrJobs() {
        context.withInitializer(new ConfigDataApplicationContextInitializer())
            .withPropertyValues("spring.profiles.active=local", "DB_URL=jdbc:mysql://127.0.0.1:3306/hebtu_platform")
            .run(application -> {
                assertThat(application).hasNotFailed();
                assertTrue(application.getEnvironment().getProperty("spring.datasource.url").startsWith("jdbc:mysql://127.0.0.1:3306/"));
                assertTrue("8080".equals(application.getEnvironment().getProperty("server.port")));
                assertThat(application).doesNotHaveBean(AiReviewRecoveryRunner.class);
                assertThat(application).doesNotHaveBean(WechatStatsSyncJob.class);
                // Read only the presence of the existing SDK configuration; never expose its value.
                if (new ClassPathResource("application-dev.yaml").exists()) {
                    assertTrue(application.getEnvironment().containsProperty("wx.mp.app-id"));
                }
            });
        verifyNoInteractions(reviews, wechat, articles);
    }

    private Properties properties(String resource) {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource(resource));
        return factory.getObject();
    }
}
