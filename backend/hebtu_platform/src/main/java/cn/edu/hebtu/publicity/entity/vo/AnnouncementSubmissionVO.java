package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class AnnouncementSubmissionVO {
    private Long id;
    private Long announcementId;
    private String announcementTitle;
    private Long studentId;
    private String studentName;
    private Long teamId;
    private String teamName;
    private String title;
    private String content;
    private Boolean isRead;
    private LocalDateTime submittedTime;
}
