package cn.edu.hebtu.publicity.utils;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import cn.edu.hebtu.publicity.exception.BusinessException;
import me.chanjar.weixin.common.bean.result.WxMediaUploadResult;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.freepublish.WxMpFreePublishStatus;
import me.chanjar.weixin.mp.bean.material.WxMpMaterial;
import me.chanjar.weixin.mp.bean.material.WxMpMaterialUploadResult;

/**
 * 微信公众号工具类集成测试
 * <p>
 * 使用说明：
 * 1. 确保在 backend/hebtu_platform/.env 或 application.yaml 中配置了真实的 WX_MP_APPID 和 WX_MP_SECRET。
 * 2. 移除 @Disabled 注解，并替换测试用例中真实的 openId、templateId 等信息。
 * 3. 运行测试方法，查看控制台输出及微信端实际效果。
 */
@org.junit.jupiter.api.Disabled("涉及数据库或外部发送，仅允许迁移到隔离测试环境后人工验证")
@SpringBootTest
public class WechatMpUtilsTest {

    @Autowired
    private WechatMpUtils wechatMpUtils;

    @Test
//    @Disabled("需要提供真实测试号凭据和OpenID后开启")
    public void testSendTemplateMsg() {
        String testOpenId = "ofcDW2NwFQBLoGAAHufsmjJUECsE"; // 替换为关注了测试号的微信号 OpenID
        String templateId = "eKRURW6liqkJBtT1MInWNRahJf9kfEdFjzSMnXIGLK8"; // 替换为测试号后台创建的模板 ID

        Map<String, String> params = new HashMap<>();
        params.put("first", "您有一条新的审核通知");
        params.put("keyword1", "文章标题示例");
        params.put("keyword2", "待审核");
        params.put("remark", "请及时登录平台处理。");

        String msgId = wechatMpUtils.sendTemplateMsg(testOpenId, templateId, "http://example.com", params);

        System.out.println("模板消息发送成功，消息ID: " + msgId);
        assertNotNull(msgId, "返回的消息 ID 不应为空");
    }
//    P0HNTb6P9eidbSn0tjSXfflNvD4D0uTTXx-uuZsqPqdcwt0zYSaXqwakizXSVVjg
//    b4ZQ2LZY7b7pqttkwT_ucj0rIQKt4G3g5SbuNZghE95nZp0JPRjUxqWEOtYQSspN
    @Test
//    @Disabled("需要提供真实测试号凭据和临时素材ID后开启")
    public void testAddDraftAndPublish() {
        // 注：需要先通过微信接口上传一张临时图片获得 thumbMediaId
        String thumbMediaId = "P0HNTb6P9eidbSn0tjSXfflNvD4D0uTTXx-uuZsqPqdcwt0zYSaXqwakizXSVVjg";

        String title = "集成测试：自动发布文章";
        String content = "<p>这是一篇通过 WechatMpUtils 自动发布的集成测试文章内容。</p>";
        String author = "一站式平台";

        // 1. 新增草稿
        String draftMediaId = wechatMpUtils.addDraft(title, content, author, thumbMediaId);
        System.out.println("新增草稿成功，Media ID: " + draftMediaId);
        assertNotNull(draftMediaId, "草稿 Media ID 不应为空");

        // 2. 提交发布
        System.out.println(massSendAll(draftMediaId));
//        String publishId = wechatMpUtils.submitPublish(draftMediaId);
//        System.out.println("提交发布成功，Publish ID: " + publishId);
//        assertNotNull(publishId, "发布 ID 不应为空");
    }

    // 新增：直接注入 WxMpService 以调用素材接口
    @Autowired
    private WxMpService wxMpService;

    // ... (你原来的 testSendTemplateMsg 和 testAddDraftAndPublish)

//    @Test
//    public void testUploadImage() throws Exception {
//        // 1. 替换成你本地电脑上一张真实图片的绝对路径
//        File imageFile = new File("D:\\System\\Pictures\\支教\\2.jpg");
//
//        if (!imageFile.exists()) {
//            System.out.println("图片不存在，请检查路径！");
//            return;
//        }
//
//        // 2. 调用微信接口，上传临时图片素材 (image)
//        // 注意：微信测试号环境一般推荐使用临时素材接口，有效期3天
//        WxMediaUploadResult result = wxMpService.getMaterialService().mediaUpload("image", imageFile);
//
//        // 3. 打印拿到的 Media ID
//        System.out.println("========== 图片上传成功 ==========");
//        System.out.println("请复制这个 thumbMediaId: " + result.getMediaId());
//        System.out.println("==================================");
//
//    }
//    新增草稿成功，Media ID: P0HNTb6P9eidbSn0tjSXfVillC0uKrmcoF5jKu2ayiWp8ru-3C94VsXIlsDpWNma
//    提交发布成功，Publish ID: 2247483653

    @Test
    public void testCheckPublishStatus() throws Exception {
        // 把你刚才拿到的 Publish ID 填到这里
        String publishId = "2247483653";

        WxMpFreePublishStatus status =
                wxMpService.getFreePublishService().getPushStatus(publishId);

        System.out.println("发布状态: " + status.getPublish_status());
        if (status.getArticle_detail() != null && !status.getArticle_detail().getItem().isEmpty()) {
            System.out.println("文章链接: " + status.getArticle_detail().getItem().get(0).getArticle_url());
        }
    }

    @Test
    public void testUploadImage() throws Exception {
        File imageFile = new File("D:\\System\\Pictures\\支教\\2.jpg");

        if (!imageFile.exists()) {
            System.out.println("图片不存在，请检查路径！");
            return;
        }

        // 修改这里：调用永久素材上传接口
        WxMpMaterial material = new WxMpMaterial();
        material.setFile(imageFile);
        material.setName("封面测试图");

        WxMpMaterialUploadResult result = wxMpService.getMaterialService().materialFileUpload("image", material);

        System.out.println("========== 永久图片素材上传成功 ==========");
        System.out.println("请复制这个 thumbMediaId: " + result.getMediaId());
        System.out.println("==========================================");
    }

    /**
     * 将草稿箱内的文章进行【群发】（会推送给所有粉丝手机）
     *
     * @param draftMediaId 草稿的 Media ID
     * @return 群发任务的 Msg ID
     */
    public String massSendAll(String draftMediaId) {
        try {
            me.chanjar.weixin.mp.bean.WxMpMassTagMessage massMessage = new me.chanjar.weixin.mp.bean.WxMpMassTagMessage();
            massMessage.setMsgType(me.chanjar.weixin.common.api.WxConsts.MassMsgType.MPNEWS);
            massMessage.setMediaId(draftMediaId);
            // setSendAll(true) 表示发给所有粉丝
            massMessage.setSendAll(true);

            me.chanjar.weixin.mp.bean.result.WxMpMassSendResult result =
                    wxMpService.getMassMessageService().massGroupMessageSend(massMessage);

            return result.getMsgId();
        } catch (WxErrorException e) {
//            log.error("微信草稿群发失败: {}", e.getMessage(), e);
            throw new BusinessException("微信草稿群发失败: " + e.getError().getErrorMsg());
        }
    }
}
