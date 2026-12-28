package cn.edu.hebtu.publicity;

import cn.edu.hebtu.publicity.mapper.ArticlePublishMapper;
import cn.edu.hebtu.publicity.utils.WechatMpUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

@org.junit.jupiter.api.Disabled("涉及数据库或外部发送，仅允许迁移到隔离测试环境后人工验证")
@SpringBootTest
public class FixArticleUrlTest {

    @Autowired
    private WechatMpUtils wechatMpUtils;

    @Autowired
    private org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @Test
    public void testFixUrls() {
        // Find recent sync tasks for wechat
        List<Map<String, Object>> tasks = jdbcTemplate.queryForList("SELECT * FROM bus_article_sync_task WHERE channel = 'wechat' ORDER BY id DESC LIMIT 5");
        for (Map<String, Object> task : tasks) {
            System.out.println("Task: " + task);
            String taskId = (String) task.get("task_id");
            if (taskId != null) {
                // Try polling for it
                String url = wechatMpUtils.getArticleUrlWithPolling(taskId);
                System.out.println("Fetched URL for " + taskId + ": " + url);
                if (url != null) {
                    Long articleId = (Long) task.get("article_id");
                    jdbcTemplate.update("UPDATE bus_article SET external_url = ? WHERE id = ?", url, articleId);
                    System.out.println("Updated article " + articleId + " with url: " + url);
                }
            }
        }
    }
}