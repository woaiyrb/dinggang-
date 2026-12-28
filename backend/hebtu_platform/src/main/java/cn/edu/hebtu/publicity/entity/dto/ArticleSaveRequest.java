package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;
import lombok.Data;

/**
 * 新建、保存草稿、编辑稿件请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ArticleSaveRequest {

    private Long id;

    private String title;

    private String summary;

    private String content;

    private Long categoryId;

    private Integer type;

    private String videoUrl;

    private String coverUrl;

    private Integer videoDurationSeconds;

    private Boolean isSubmit;

    private List<ArticleAssetRequest> assets;
}
