package cn.edu.hebtu.publicity.utils;

import cn.edu.hebtu.publicity.config.WechatMiniProperties;
import cn.edu.hebtu.publicity.entity.enums.WechatNotifyType;
import cn.edu.hebtu.publicity.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.error.WxErrorException;
import cn.binarywang.wx.miniapp.api.WxMaService;
import cn.binarywang.wx.miniapp.bean.WxMaSubscribeMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class WechatMiniUtils {

    private final WxMaService wxMaService;
    private final WechatMiniProperties wechatMiniProperties;

    /**
     * 发送小程序订阅消息
     *
     * @param openId   目标用户的小程序 OpenId
     * @param notifyType 通知类型
     * @param page     点击卡片跳转的小程序页面路径
     * @param params   模板参数 (key: 变量名, value: 变量值)
     */
    public void sendSubscribeMsg(String openId, WechatNotifyType notifyType, String page, Map<String, String> params) {
        String templateId = getTemplateId(notifyType);
        if (templateId == null || templateId.trim().isEmpty()) {
            log.warn("通知类型 {} 未配置对应的小程序订阅模板 ID，跳过发送。", notifyType);
            return;
        }

        try {
            List<WxMaSubscribeMessage.MsgData> dataList = new ArrayList<>();
            if (params != null) {
                params.forEach((key, value) -> dataList.add(new WxMaSubscribeMessage.MsgData(key, value)));
            }

            WxMaSubscribeMessage subscribeMessage = WxMaSubscribeMessage.builder()
                    .toUser(openId)
                    .templateId(templateId)
                    .page(page)
                    .data(dataList)
                    .build();

            wxMaService.getSubscribeService().sendSubscribeMsg(subscribeMessage);
            log.info("小程序订阅消息发送成功: openId={}, templateId={}", openId, templateId);
        } catch (WxErrorException e) {
            log.error("发送小程序订阅消息失败: openId={}, templateId={}, error={}", openId, templateId, e.getMessage(), e);
            throw new BusinessException("小程序订阅消息发送失败: " + e.getError().getErrorMsg());
        }
    }

    private String getTemplateId(WechatNotifyType type) {
        if (type == WechatNotifyType.AUDIT_RESULT) {
            return wechatMiniProperties.getAuditTemplateId();
        } else if (type == WechatNotifyType.PLATFORM_ANNOUNCEMENT) {
            return wechatMiniProperties.getAnnouncementTemplateId();
        }
        return null;
    }
}
