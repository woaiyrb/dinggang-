package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class BusPdfManual {

    private Long id;

    private String manualName;

    private String fileUrl;

    private String coverUrl;

    private Long teamId;

    private Long articleId;

    private Integer sortOrder;

    private Integer status;

    private String rejectReason;

    private Integer viewCount;

    private Integer likeCount;

    private Integer commentCount;

    private Integer favoriteCount;

    private Integer shareCount;

    private Integer isDeleted;

    private Long uploaderId;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
