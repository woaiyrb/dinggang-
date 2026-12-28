package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 审核人直接修改稿件时提交的可编辑字段。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class AuditArticleEditRequest {

    private String title;

    private String summary;

    private String content;

    private Long categoryId;

    private Integer type;

    private String videoUrl;

    private String coverUrl;

    private Integer videoDurationSeconds;
}
