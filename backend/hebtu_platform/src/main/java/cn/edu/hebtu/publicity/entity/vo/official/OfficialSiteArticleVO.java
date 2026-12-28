package cn.edu.hebtu.publicity.entity.vo.official;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

/**
 * 官网系统集成发布文章响应 data。
 * <p>成功时为 {articleId, status, statusText}，文章已直接发布（status=2）。</p>
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class OfficialSiteArticleVO {

    private Long articleId;

    private Integer status;

    private String statusText;
}
