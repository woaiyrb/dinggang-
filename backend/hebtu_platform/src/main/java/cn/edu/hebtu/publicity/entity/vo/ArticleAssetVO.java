package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 稿件资源展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ArticleAssetVO {

    private Long id;

    private Long articleId;

    private Integer assetType;

    private String url;

    private String fileName;

    private Long fileSize;

    private Integer durationSeconds;

    private Integer sortNo;

    private LocalDateTime gmtCreate;
}
