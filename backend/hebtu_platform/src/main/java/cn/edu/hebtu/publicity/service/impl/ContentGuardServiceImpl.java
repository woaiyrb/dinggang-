package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.enums.CheckType;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 投稿内容安全清洗与 AI 审核编排。
 */
@Service
@RequiredArgsConstructor
public class ContentGuardServiceImpl implements ContentGuardService {

    private final SensitiveAiCheckService sensitiveAiCheckService;

    private final HtmlReviewTextCleaner textCleaner;

    @Override
    public ContentCheckResult check(ContentCheckRequest request) {
        ContentCheckResult result = checkBasic(request);
        if (!result.isPassed()) {
            return result;
        }
        for (ContentCheckIssueVO issue : sensitiveAiCheckService.check(buildReviewText(request))) {
            result.addIssue(issue);
        }
        return result;
    }

    @Override
    public ContentCheckResult checkLocal(ContentCheckRequest request) {
        return checkBasic(request);
    }

    @Override
    public ContentCheckResult checkBasic(ContentCheckRequest request) {
        ContentCheckResult result = new ContentCheckResult();
        String title = request == null ? null : request.getTitle();
        String content = request == null ? null : request.getContent();
        String cleanedContent = textCleaner.sanitizeStoredHtml(content);
        result.setCleanedContent(cleanedContent);

        if (!StringUtils.hasText(title)) {
            result.addIssue(new ContentCheckIssueVO(CheckType.REQUIRED_FIELD, "标题不能为空", null, null, null));
        }
        if (!StringUtils.hasText(textCleaner.toReviewText(content))) {
            result.addIssue(new ContentCheckIssueVO(CheckType.REQUIRED_FIELD, "正文不能为空", null, null, null));
        }
        return result;
    }

    @Override
    public String buildReviewText(ContentCheckRequest request) {
        String title = request == null ? "" : textCleaner.toReviewText(request.getTitle());
        String content = request == null ? "" : textCleaner.toReviewText(request.getContent());
        return "标题：" + title + "\n正文：" + content;
    }
}
