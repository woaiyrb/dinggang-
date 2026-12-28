package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PdfManualCommentVO {

    private Long id;

    @JsonProperty("manual_id")
    private Long manualId;

    @JsonProperty("user_id")
    private Long userId;

    @JsonProperty("user_name")
    private String userName;

    @JsonProperty("avatar_url")
    private String avatarUrl;

    private String content;

    @JsonProperty("like_count")
    private Integer likeCount;

    @JsonProperty("gmt_create")
    private LocalDateTime gmtCreate;
}

