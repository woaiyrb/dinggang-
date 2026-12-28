package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 稿件图片/视频资源元数据。
 */
@Data
public class ArticleAsset {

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
