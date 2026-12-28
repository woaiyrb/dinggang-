package cn.edu.hebtu.publicity.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.config.SensitiveAiProperties;
import cn.edu.hebtu.publicity.entity.vo.SensitiveWordVO;
import cn.edu.hebtu.publicity.mapper.SensitiveWordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class SiliconFlowSensitiveAiCheckServiceTest {

    @Test
    void shouldRetryRetryableHttpStatusAndKeepAllRulesInPrompt() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        AtomicReference<String> requestBody = new AtomicReference<>();
        ExecutorService executor = Executors.newCachedThreadPool();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.setExecutor(executor);
        server.createContext("/v1/chat/completions", exchange -> {
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            if (requestCount.incrementAndGet() == 1) {
                respond(exchange, 503, "service unavailable");
                return;
            }
            respond(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"{\\\"result\\\":{\\\"violations\\\":[{\\\"ruleId\\\":\\\"11\\\",\\\"rule_text\\\":\\\"不得包含侮辱性表达\\\",\\\"matched_text\\\":\\\"“你就是个傻逼”\\\",\\\"advice\\\":\\\"请修改措辞\\\"}]}}\"}}]}");
        });
        server.start();

        try {
            SensitiveAiProperties properties = new SensitiveAiProperties();
            properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
            properties.setApiKey("test-key");
            properties.setModel("test-model");
            properties.setTimeoutSeconds(2);
            properties.setMaxAttempts(2);
            properties.setRetryDelayMillis(0);

            SensitiveWordMapper sensitiveWordMapper = mock(SensitiveWordMapper.class);
            SensitiveWordVO firstRule = rule(11L, "不得包含侮辱性表达");
            SensitiveWordVO secondRule = rule(12L, "不得包含暴力威胁");
            when(sensitiveWordMapper.selectActiveRules()).thenReturn(List.of(firstRule, secondRule));
            SiliconFlowSensitiveAiCheckService service = new SiliconFlowSensitiveAiCheckService(
                properties,
                sensitiveWordMapper,
                new ObjectMapper()
            );

            var issues = service.check("标题：测试\n正文：你就是个傻逼");

            assertThat(issues).singleElement().satisfies(issue -> {
                assertThat(issue.getRuleId()).isEqualTo(11L);
                assertThat(issue.getText()).isEqualTo("你就是个傻逼");
            });
            assertThat(requestCount).hasValue(2);
            assertThat(requestBody.get()).contains(
                "[规则ID=11] 不得包含侮辱性表达",
                "[规则ID=12] 不得包含暴力威胁"
            );
            assertThat(new ObjectMapper().readTree(requestBody.get()).path("response_format").path("type").asText())
                .isEqualTo("json_object");
            assertThat(new ObjectMapper().readTree(requestBody.get()).path("enable_thinking").asBoolean())
                .isFalse();
        } finally {
            server.stop(0);
            executor.shutdownNow();
        }
    }

    @Test
    void shouldMapSnippetWhenModelOmitsTemplateSeparators() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        ExecutorService executor = Executors.newCachedThreadPool();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.setExecutor(executor);
        server.createContext("/v1/chat/completions", exchange -> {
            requestCount.incrementAndGet();
            respond(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"{\\\"issues\\\":[{\\\"rule_id\\\":50623,\\\"rule\\\":\\\"不得包含侮辱谩骂\\\",\\\"text\\\":\\\"【活动地点】你他妈的\\\",\\\"suggestion\\\":\\\"请修改措辞\\\"}]}\"}}]}");
        });
        server.start();

        try {
            SensitiveAiProperties properties = propertiesFor(server);
            SensitiveWordMapper sensitiveWordMapper = mock(SensitiveWordMapper.class);
            when(sensitiveWordMapper.selectActiveRules()).thenReturn(List.of(rule(50623L, "不得包含侮辱谩骂")));
            SiliconFlowSensitiveAiCheckService service = new SiliconFlowSensitiveAiCheckService(
                properties,
                sensitiveWordMapper,
                new ObjectMapper()
            );

            var issues = service.check("标题：5525\n正文：【活动地点】_____你他妈的_____\n【参与人员】__________");

            assertThat(issues).singleElement().satisfies(issue -> {
                assertThat(issue.getRuleId()).isEqualTo(50623L);
                assertThat(issue.getText()).isEqualTo("【活动地点】_____你他妈的");
            });
            assertThat(requestCount).hasValue(1);
        } finally {
            server.stop(0);
            executor.shutdownNow();
        }
    }

    @Test
    void shouldRequestOneCorrectedResponseWhenFirstIssueCannotBeMapped() throws Exception {
        AtomicInteger requestCount = new AtomicInteger();
        ExecutorService executor = Executors.newCachedThreadPool();
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.setExecutor(executor);
        server.createContext("/v1/chat/completions", exchange -> {
            if (requestCount.incrementAndGet() == 1) {
                respond(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"{\\\"issues\\\":[{\\\"rule_id\\\":999,\\\"text\\\":\\\"概括后的违规内容\\\"}]}\"}}]}");
                return;
            }
            respond(exchange, 200, "{\"choices\":[{\"message\":{\"content\":\"{\\\"issues\\\":[{\\\"rule_id\\\":11,\\\"rule\\\":\\\"不得包含侮辱性表达\\\",\\\"text\\\":\\\"你就是个傻逼\\\",\\\"suggestion\\\":\\\"请修改措辞\\\"}]}\"}}]}");
        });
        server.start();

        try {
            SensitiveAiProperties properties = propertiesFor(server);
            SensitiveWordMapper sensitiveWordMapper = mock(SensitiveWordMapper.class);
            when(sensitiveWordMapper.selectActiveRules()).thenReturn(List.of(rule(11L, "不得包含侮辱性表达")));
            SiliconFlowSensitiveAiCheckService service = new SiliconFlowSensitiveAiCheckService(
                properties,
                sensitiveWordMapper,
                new ObjectMapper()
            );

            var issues = service.check("标题：测试\n正文：你就是个傻逼");

            assertThat(issues).singleElement().satisfies(issue -> {
                assertThat(issue.getRuleId()).isEqualTo(11L);
                assertThat(issue.getText()).isEqualTo("你就是个傻逼");
            });
            assertThat(requestCount).hasValue(2);
        } finally {
            server.stop(0);
            executor.shutdownNow();
        }
    }

    private static SensitiveAiProperties propertiesFor(HttpServer server) {
        SensitiveAiProperties properties = new SensitiveAiProperties();
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setApiKey("test-key");
        properties.setModel("test-model");
        properties.setTimeoutSeconds(2);
        properties.setMaxAttempts(1);
        properties.setRetryDelayMillis(0);
        return properties;
    }

    private static SensitiveWordVO rule(Long id, String word) {
        SensitiveWordVO rule = new SensitiveWordVO();
        rule.setId(id);
        rule.setWord(word);
        rule.setStatus(1);
        return rule;
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
