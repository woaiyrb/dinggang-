package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PdfManualComment {

    private Long id;

    private Long manualId;

    private Long userId;

    private String content;

    private Integer status;

    private Integer likeCount;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}

