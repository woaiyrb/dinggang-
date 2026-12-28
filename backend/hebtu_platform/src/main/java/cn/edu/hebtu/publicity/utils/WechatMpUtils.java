package cn.edu.hebtu.publicity.utils;

import cn.edu.hebtu.publicity.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.draft.WxMpAddDraft;
import me.chanjar.weixin.mp.bean.draft.WxMpDraftArticles;
import me.chanjar.weixin.mp.bean.template.WxMpTemplateData;
import me.chanjar.weixin.mp.bean.template.WxMpTemplateMessage;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class WechatMpUtils {

    private final WxMpService wxMpService;

    /**
     * 发送模板消息
     *
     * @param openId     目标用户的 OpenId
     * @param templateId 模板 ID
     * @param jumpUrl    点击卡片跳转的 URL
     * @param params     模板参数 (key: 变量名, value: 变量值)
     * @return 微信服务器返回的消息 ID
     */
    public String sendTemplateMsg(String openId, String templateId, String jumpUrl, Map<String, String> params) {
        try {
            List<WxMpTemplateData> templateDataList = params.entrySet().stream()
                    .map(entry -> new WxMpTemplateData(entry.getKey(), entry.getValue()))
                    .collect(Collectors.toList());

            WxMpTemplateMessage templateMessage = WxMpTemplateMessage.builder()
                    .toUser(openId)
                    .templateId(templateId)
                    .url(jumpUrl)
                    .data(templateDataList)
                    .build();

            return wxMpService.getTemplateMsgService().sendTemplateMsg(templateMessage);
        } catch (WxErrorException e) {
            log.error("发送微信模板消息失败: {}", e.getMessage(), e);
            throw new BusinessException("微信通知发送失败: " + e.getError().getErrorMsg());
        }
    }

    /**
     * 新增草稿箱文章
     *
     * @param title        标题
     * @param content      正文 (HTML)
     * @param author       作者
     * @param thumbMediaId 封面图片在微信素材库的 Media ID
     * @return 成功保存后返回的草稿 Media ID
     */
    public String addDraft(String title, String content, String author, String thumbMediaId) {
        try {
            WxMpDraftArticles article = new WxMpDraftArticles();
            article.setTitle(title);
            article.setContent(content);
            article.setAuthor(author);
            article.setThumbMediaId(thumbMediaId);
            
            WxMpAddDraft draft = new WxMpAddDraft();
            // 初始化 list 或者直接 set 避免 NPE
            draft.setArticles(java.util.Collections.singletonList(article));

            return wxMpService.getDraftService().addDraft(draft);
        } catch (WxErrorException e) {
            log.error("添加微信草稿失败: {}", e.getMessage(), e);
            throw new BusinessException("添加微信草稿失败: " + e.getError().getErrorMsg());
        }
    }

    /**
     * 将草稿箱内的文章提交群发发布
     *
     * @param draftMediaId 草稿的 Media ID
     * @return 发布任务的 Publish ID，可用于查询发布状态
     */
    public String submitPublish(String draftMediaId) {
        try {
            return wxMpService.getFreePublishService().submit(draftMediaId);
        } catch (WxErrorException e) {
            log.error("微信草稿发布失败: {}", e.getMessage(), e);
            throw new BusinessException("微信草稿发布失败: " + e.getError().getErrorMsg());
        }
    }

    /**
     * 根据 Media ID 群发给所有用户
     *
     * @param draftMediaId 草稿的 Media ID
     * @return 消息 ID
     */
    public String massSendAll(String draftMediaId) {
        try {
            me.chanjar.weixin.mp.bean.WxMpMassTagMessage massMessage = new me.chanjar.weixin.mp.bean.WxMpMassTagMessage();
            massMessage.setMsgType(me.chanjar.weixin.common.api.WxConsts.MassMsgType.MPNEWS);
            massMessage.setMediaId(draftMediaId);
            massMessage.setSendAll(true);
            return wxMpService.getMassMessageService().massGroupMessageSend(massMessage).getMsgId();
        } catch (WxErrorException e) {
            log.error("微信草稿群发失败: {}", e.getMessage(), e);
            throw new BusinessException("微信草稿群发失败: " + e.getError().getErrorMsg());
        }
    }

    /**
     * 短轮询获取发布后的外链 URL
     *
     * @param publishId 发布任务 ID
     * @return 发布的 URL 或 null
     */
    public String getArticleUrlWithPolling(String publishId) {
        // 短轮询最多等 5 秒，如果不出来直接返回 null，以后再补全
        for (int i = 0; i < 5; i++) {
            try {
                Thread.sleep(1000);
                String url = getArticleUrlNow(publishId);
                if (url != null) return url;
            } catch (Exception e) {
                log.warn("查询发布状态异常或等待中: {}", e.getMessage());
            }
        }
        return null;
    }

    /**
     * 不等待，立即查一次发布状态。用于读时补全。
     */
    public String getArticleUrlNow(String publishId) {
        try {
            me.chanjar.weixin.mp.bean.freepublish.WxMpFreePublishStatus status = wxMpService.getFreePublishService().getPushStatus(publishId);
            if (status.getArticle_detail() != null && status.getArticle_detail().getItem() != null && !status.getArticle_detail().getItem().isEmpty()) {
                return status.getArticle_detail().getItem().get(0).getArticle_url();
            }
        } catch (Exception e) {
            log.warn("即时查询发布状态异常: {}", e.getMessage());
        }
        return null;
    }
}
