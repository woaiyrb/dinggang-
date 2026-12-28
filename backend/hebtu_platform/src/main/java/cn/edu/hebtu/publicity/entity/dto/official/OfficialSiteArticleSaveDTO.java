package cn.edu.hebtu.publicity.entity.dto.official;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 官网系统集成发布文章请求 DTO（对应官网 /api/v1/integration/articles）。
 * <p>仅允许 title/categoryCode/coverUrl/content/link 字段；
 * status/isVisible/weight/isPinned 由官网服务端固定设置，调用方传入会被拒绝。</p>
 */
@Data
public class OfficialSiteArticleSaveDTO {

    /**
     * 文章标题（必填，最多 200 字符）。
     */
    private String title;

    /**
     * 所属分类编码（必填，最多 50 位）。
     */
    @JsonProperty("categoryCode")
    private String categoryCode;

    /**
     * 封面图 URL（可选，最多 500 位）。
     */
    @JsonProperty("coverUrl")
    private String coverUrl;

    /**
     * 正文内容（必填，最多 200 万字符，HTML 富文本）。
     */
    private String content;

    /**
     * 外链地址（可选，最多 500 位）。
     */
    private String link;
}
