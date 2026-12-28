package cn.edu.hebtu.publicity.job;

import cn.edu.hebtu.publicity.service.ArticleAiReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 应用重启后恢复已经失去异步执行任务的 AI 检测中稿件。
 */
@Component
@ConditionalOnProperty(prefix = "app.jobs", name = "ai-review-recovery-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class AiReviewRecoveryRunner implements ApplicationRunner {

    private final ArticleAiReviewService articleAiReviewService;

    @Override
    public void run(ApplicationArguments args) {
        articleAiReviewService.recoverInterruptedReviews();
    }
}
