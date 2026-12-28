package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 稿件资源元数据请求。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ArticleAssetRequest {

    private Integer assetType;

    private String url;

    private String fileName;

    private Long fileSize;

    private Integer durationSeconds;

    private Integer sortNo;
}
