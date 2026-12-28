package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Data;

/**
 * 后台稿件发布请求体。
 */
@Data
public class ArticlePublishRequest {

    /**
     * 发布渠道：system_feed、wechat、center_site、official_site。
     */
    private List<String> channels;

    /**
     * 官网中心栏目 ID，选择 center_site 时填写。
     */
    @JsonProperty("center_section_id")
    private Long centerSectionId;

    /**
     * 外部官网文章分类编码，选择 official_site 时必填。
     */
    @JsonProperty("official_site_category_code")
    private String officialSiteCategoryCode;

    /**
     * 发布备注。
     */
    @JsonProperty("publish_remark")
    private String publishRemark;

    /**
     * Optional original Official Account article URL shown to students for full reading.
     */
    @JsonProperty("external_url")
    private String externalUrl;

    /**
     * Whether to submit the created WeChat Official Account draft for publishing immediately.
     */
    @JsonProperty("wechat_auto_publish")
    private boolean wechatAutoPublish;

    /**
     * Whether comments should be enabled for the WeChat Official Account article.
     */
    @JsonProperty("wechat_need_open_comment")
    private boolean wechatNeedOpenComment;

    /**
     * Whether only fans can comment on the WeChat Official Account article.
     */
    @JsonProperty("wechat_only_fans_can_comment")
    private boolean wechatOnlyFansCanComment;

    /**
     * 发布模式：0=平台展示, 1=发布（Free Publish）, 2=群发（Mass Send）
     */
    @JsonProperty("publish_mode")
    private Integer publishMode = 0;
}
