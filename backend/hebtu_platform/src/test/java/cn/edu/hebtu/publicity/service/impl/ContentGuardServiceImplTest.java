package cn.edu.hebtu.publicity.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.enums.CheckType;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import cn.edu.hebtu.publicity.service.SensitiveAiCheckService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ContentGuardServiceImplTest {

    private final SensitiveAiCheckService sensitiveAiCheckService = mock(SensitiveAiCheckService.class);

    private final ContentGuardServiceImpl service = new ContentGuardServiceImpl(
        sensitiveAiCheckService,
        new HtmlReviewTextCleaner()
    );

    @Test
    void shouldPreserveXiumiStyleButSendOnlyCleanTextToAi() {
        when(sensitiveAiCheckService.check(anyString())).thenReturn(List.of());
        ContentCheckRequest request = new ContentCheckRequest();
        request.setTitle("投稿标题");
        request.setContent("<style>.x{color:red}</style><section onclick=bad()>第一段&nbsp;内容</section>"
            + "<script>alert(1)</script><p>第二段</p>");

        var result = service.check(request);

        assertThat(result.isPassed()).isTrue();
        assertThat(result.getCleanedContent())
            .contains("<style>.x{color:red}</style>")
            .doesNotContain("onclick", "script", "alert(1)");
        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        verify(sensitiveAiCheckService).check(textCaptor.capture());
        assertThat(textCaptor.getValue())
            .isEqualTo("标题：投稿标题\n正文：第一段 内容\n第二段")
            .doesNotContain("color:red", "<section>");
    }

    @Test
    void shouldRemoveMalformedUnsafeHtmlBeforeStorageAndReview() {
        when(sensitiveAiCheckService.check(anyString())).thenReturn(List.of());
        ContentCheckRequest request = new ContentCheckRequest();
        request.setTitle("安全测试");
        request.setContent("<section><a href='java&#x0A;script:alert(1)' srcdoc='bad'>正文</a>"
            + "<script>脚本噪声");

        var result = service.check(request);

        assertThat(result.getCleanedContent()).contains("正文").doesNotContain("script", "srcdoc", "脚本噪声");
        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        verify(sensitiveAiCheckService).check(textCaptor.capture());
        assertThat(textCaptor.getValue()).isEqualTo("标题：安全测试\n正文：正文");
    }

    @Test
    void shouldRemoveTemplateNoiseHiddenNodesAndNormalizeMalformedXiumiHtml() {
        when(sensitiveAiCheckService.check(anyString())).thenReturn(List.of());
        ContentCheckRequest request = new ContentCheckRequest();
        request.setTitle("测\u200B试\t标题");
        request.setContent("<style>.noise{display:block}</style>"
            + "<section><span>敏</span><span>感</span>&nbsp;&nbsp;正文</section>"
            + "<div style='display: none'>隐藏模板文字</div>"
            + "<div aria-hidden='true'>辅助节点文字</div>"
            + "<svg><text>矢量图文字</text></svg>"
            + "<p>第二&nbsp;&nbsp;段<!-- 编辑器注释 --></p>"
            + "<script>脚本噪声</script><textarea>表单噪声</textarea>");

        service.check(request);

        ArgumentCaptor<String> textCaptor = ArgumentCaptor.forClass(String.class);
        verify(sensitiveAiCheckService).check(textCaptor.capture());
        assertThat(textCaptor.getValue())
            .isEqualTo("标题：测试 标题\n正文：敏感 正文\n第二 段")
            .doesNotContain("noise", "隐藏模板文字", "辅助节点文字", "矢量图文字", "脚本噪声", "表单噪声");
    }

    @Test
    void shouldRejectWhenAiReturnsRuleHit() {
        ContentCheckIssueVO issue = new ContentCheckIssueVO();
        issue.setType(CheckType.SENSITIVE_WORD);
        issue.setRuleId(12L);
        issue.setRule("不得使用侮辱性表达");
        issue.setText("命中的原文");
        issue.setSuggestion("请修改措辞");
        when(sensitiveAiCheckService.check(anyString())).thenReturn(List.of(issue));
        ContentCheckRequest request = new ContentCheckRequest();
        request.setTitle("投稿标题");
        request.setContent("<p>这里包含命中的原文</p>");

        var result = service.check(request);

        assertThat(result.isPassed()).isFalse();
        assertThat(result.getIssues()).singleElement().satisfies(hit -> {
            assertThat(hit.getRuleId()).isEqualTo(12L);
            assertThat(hit.getRule()).isEqualTo("不得使用侮辱性表达");
            assertThat(hit.getText()).isEqualTo("命中的原文");
        });
    }
}
