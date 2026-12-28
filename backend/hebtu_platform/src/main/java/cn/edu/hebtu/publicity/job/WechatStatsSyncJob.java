package cn.edu.hebtu.publicity.job;

import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.chanjar.weixin.common.error.WxErrorException;
import me.chanjar.weixin.mp.api.WxMpService;
import me.chanjar.weixin.mp.bean.datacube.WxDataCubeArticleTotal;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "app.jobs", name = "wechat-stats-sync-enabled", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class WechatStatsSyncJob {

    private final WxMpService wxMpService;
    private final ArticleMapper articleMapper;

    /**
     * 每天凌晨 2 点同步前一天的微信阅读数据
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void syncWechatStats() {
        log.info("开始同步微信公众号文章阅读数据...");
        try {
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.DATE, -1);
            Date yesterday = calendar.getTime();

            List<WxDataCubeArticleTotal> articleTotals = wxMpService.getDataCubeService().getArticleTotal(yesterday, yesterday);
            if (articleTotals == null || articleTotals.isEmpty()) {
                log.info("昨日无微信公众号文章数据");
                return;
            }

            for (WxDataCubeArticleTotal total : articleTotals) {
                String title = total.getTitle();
                if (total.getDetails() == null || total.getDetails().isEmpty()) continue;
                
                Integer intPageReadUser = total.getDetails().get(0).getIntPageReadUser(); // 阅读人数
                Integer shareUser = total.getDetails().get(0).getShareUser(); // 分享人数

                Article article = articleMapper.selectOneByTitleWithExternalUrl(title);
                if (article != null) {
                    // 叠加微信数据到平台数据
                    article.setViewCount((article.getViewCount() == null ? 0 : article.getViewCount()) + intPageReadUser);
                    article.setShareCount((article.getShareCount() == null ? 0 : article.getShareCount()) + shareUser);
                    
                    // We need a method to update stats. I will just use an update query since there is no updateById
                    articleMapper.updateStats(article.getId(), article.getViewCount(), article.getShareCount());
                    log.info("同步文章数据成功，ID: {}, 标题: {}, 增加阅读: {}, 增加分享: {}", article.getId(), title, intPageReadUser, shareUser);
                }
            }
            log.info("同步微信公众号文章阅读数据完成。");
        } catch (WxErrorException e) {
            log.error("调用微信接口获取图文分析数据失败: {}", e.getMessage(), e);
        } catch (Exception e) {
            log.error("同步微信数据定时任务异常: {}", e.getMessage(), e);
        }
    }
}
