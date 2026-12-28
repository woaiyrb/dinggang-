package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PdfManualVO {

    private Long id;

    private String manualName;

    private String fileUrl;

    private String coverUrl;

    private Long teamId;

    private String teamName;

    private Long articleId;

    private String articleTitle;

    @JsonProperty("sort_no")
    private Integer sortOrder;

    private Integer status;

    private String rejectReason;

    private Long uploaderId;

    private Integer viewCount;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Integer shareCount;

    private Boolean liked;

    private Long fileSize;

    private String originalName;

    private Integer imageCount;

    private List<PreviewImageVO> previewImages;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;

    @Data
    public static class PreviewImageVO {

        private String url;

        private String thumbnailUrl;

        public PreviewImageVO(String url, String thumbnailUrl) {
            this.url = url;
            this.thumbnailUrl = thumbnailUrl;
        }
    }
}
