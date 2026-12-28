package cn.edu.hebtu.publicity.service.impl;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.dto.XiumiCallbackRequest;
import cn.edu.hebtu.publicity.entity.pojo.XiumiSession;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.config.XiumiProperties;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.CategoryMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.XiumiSessionMapper;
import cn.edu.hebtu.publicity.service.ContentGuardService;
import cn.edu.hebtu.publicity.service.FileStorageService;
import org.junit.jupiter.api.Test;

class XiumiServiceImplTest {

    private final XiumiSessionMapper xiumiSessionMapper = mock(XiumiSessionMapper.class);
    private final ArticleMapper articleMapper = mock(ArticleMapper.class);
    private final CategoryMapper categoryMapper = mock(CategoryMapper.class);
    private final TeamMapper teamMapper = mock(TeamMapper.class);
    private final ContentGuardService contentGuardService = mock(ContentGuardService.class);
    private final XiumiProperties xiumiProperties = new XiumiProperties();
    private final FileStorageService fileStorageService = mock(FileStorageService.class);
    private final XiumiServiceImpl service = new XiumiServiceImpl(
        xiumiSessionMapper,
        articleMapper,
        categoryMapper,
        teamMapper,
        contentGuardService,
        xiumiProperties,
        fileStorageService
    );

    @Test
    void shouldWriteCallbackHtmlIntoArticleContent() {
        XiumiSession session = new XiumiSession();
        session.setId(1L);
        session.setArticleId(9L);
        session.setSessionKey("abc");
        when(xiumiSessionMapper.selectBySessionKey("abc")).thenReturn(session);
        ContentCheckResult result = new ContentCheckResult();
        result.setCleanedContent("<section>秀米正文</section>");
        when(contentGuardService.checkBasic(any(ContentCheckRequest.class))).thenReturn(result);
        XiumiCallbackRequest request = new XiumiCallbackRequest();
        request.setSessionKey("abc");
        request.setTitle("秀米标题");
        request.setHtml("<section>秀米正文</section>");
        request.setCoverUrl("https://example.com/cover.jpg");
        request.setXiumiId("xm-1");

        service.handleCallback(request);

        verify(articleMapper).updateContentFromXiumi(
            eq(9L),
            eq("秀米标题"),
            eq("<section>秀米正文</section>"),
            eq("https://example.com/cover.jpg")
        );
        verify(xiumiSessionMapper).markCallback(eq(1L), eq("xm-1"), any(String.class));
    }
}
