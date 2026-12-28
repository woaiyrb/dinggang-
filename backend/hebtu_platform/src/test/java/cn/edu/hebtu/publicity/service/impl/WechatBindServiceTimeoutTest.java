package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.mapper.UserMapper;
import me.chanjar.weixin.common.util.http.apache.DefaultApacheHttpClientBuilder;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.config.impl.WxMpDefaultConfigImpl;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

class WechatBindServiceTimeoutTest {
    @Test
    void officialAccountHttpCallsUseBoundedTimeoutsAndRetries() {
        WxMpService wxMpService = mock(WxMpService.class);
        WxMpDefaultConfigImpl config = new WxMpDefaultConfigImpl();
        config.setAppId("test-app");
        when(wxMpService.getWxMpConfigStorage()).thenReturn(config);
        WechatBindServiceImpl service = new WechatBindServiceImpl(
            wxMpService,
            mock(UserMapper.class),
            mock(ApplicationEventPublisher.class)
        );

        service.configureWechatHttpTimeouts();

        DefaultApacheHttpClientBuilder builder = DefaultApacheHttpClientBuilder.get();
        assertEquals(2_000, builder.getConnectionRequestTimeout());
        assertEquals(2_000, builder.getConnectionTimeout());
        assertEquals(3_000, builder.getSoTimeout());
        assertEquals(1, config.getMaxRetryTimes());
        assertEquals(0, config.getRetrySleepMillis());
        verify(wxMpService).initHttp();
    }
}
