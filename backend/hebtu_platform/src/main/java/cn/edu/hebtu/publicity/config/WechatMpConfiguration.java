package cn.edu.hebtu.publicity.config;

import cn.edu.hebtu.publicity.mapper.ArticlePublishMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.service.IWechatBindService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.api.WxConsts.EventType;
import me.chanjar.weixin.common.api.WxConsts.XmlMsgType;
import me.chanjar.weixin.mp.api.WxMpMessageRouter;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.result.WxMpUser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class WechatMpConfiguration {

    private final ArticlePublishMapper articlePublishMapper;
    private final UserMapper userMapper;
    private final IWechatBindService wechatBindService;

    @Bean
    public WxMpMessageRouter messageRouter(WxMpService wxMpService) {
        final WxMpMessageRouter newRouter = new WxMpMessageRouter(wxMpService);

        // 处理带参数二维码的扫码事件 (用户已关注时)
        newRouter.rule().async(false).msgType(XmlMsgType.EVENT)
            .event(EventType.SCAN).handler((wxMessage, context, mpService, sessionManager) -> {
                String eventKey = wxMessage.getEventKey();
                if (eventKey != null && !eventKey.isEmpty()) {
                    wechatBindService.handleScanEvent(eventKey, wxMessage.getFromUser());
                }
                return null;
            }).next();

        // 处理带参数二维码的关注事件 (用户未关注时)
        newRouter.rule().async(false).msgType(XmlMsgType.EVENT)
            .event(EventType.SUBSCRIBE).handler((wxMessage, context, mpService, sessionManager) -> {
                String eventKey = wxMessage.getEventKey();
                if (eventKey != null && eventKey.startsWith("qrscene_")) {
                    String sceneId = eventKey.replace("qrscene_", "");
                    wechatBindService.handleScanEvent(sceneId, wxMessage.getFromUser());
                }
                return null;
            }).next();

        // 记录所有事件的日志，并尝试提取 UnionID 更新 oa_openid
        newRouter.rule().handler((wxMessage, context, mpService, sessionManager) -> {
            log.info("收到微信消息/事件: Type: {}, Event: {}, MsgId: {}, FromUser: {}", wxMessage.getMsgType(), wxMessage.getEvent(), wxMessage.getMsgId(), wxMessage.getFromUser());
            
            try {
                // 如果是关注事件或是普通消息，我们尝试获取用户基本信息并更新 oa_openid
                if (wxMessage.getFromUser() != null) {
                    WxMpUser wxMpUser = mpService.getUserService().userInfo(wxMessage.getFromUser());
                    if (wxMpUser != null && wxMpUser.getUnionId() != null) {
                        int updated = userMapper.updateOaOpenidByUnionid(wxMpUser.getUnionId(), wxMpUser.getOpenId());
                        if (updated > 0) {
                            log.info("成功绑定公众号 OpenID: {} 到 UnionID: {}", wxMpUser.getOpenId(), wxMpUser.getUnionId());
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("尝试获取并更新微信用户 UnionID 失败", e);
            }
            return null;
        }).next();

        // 群发任务结束事件
        newRouter.rule().async(false).msgType(XmlMsgType.EVENT)
            .event(EventType.MASS_SEND_JOB_FINISH).handler((wxMessage, context, mpService, sessionManager) -> {
                String msgId = wxMessage.getMsgId() != null ? String.valueOf(wxMessage.getMsgId()) : null;
                String articleUrl = null;
                if (wxMessage.getArticleUrlResult() != null 
                    && wxMessage.getArticleUrlResult().getResultList() != null 
                    && !wxMessage.getArticleUrlResult().getResultList().isEmpty()) {
                    articleUrl = wxMessage.getArticleUrlResult().getResultList().get(0).getArticleUrl();
                }
                String status = wxMessage.getStatus();

                log.info("群发任务结束: msgId={}, status={}, articleUrl={}", msgId, status, articleUrl);

                // 如果状态成功且有链接，则更新数据库
                if (msgId != null && articleUrl != null && (status != null && status.startsWith("send success"))) {
                    try {
                        int updated = articlePublishMapper.updateArticleUrlByWechatMsgId(msgId, articleUrl);
                        log.info("成功绑定群发文章链接，影响行数: {}", updated);
                    } catch (Exception e) {
                        log.error("绑定群发文章链接失败", e);
                    }
                }
                return null;
            }).end();

        return newRouter;
    }
}
