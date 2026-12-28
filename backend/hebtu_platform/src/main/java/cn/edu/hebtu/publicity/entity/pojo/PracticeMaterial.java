package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

@Data
public class PracticeMaterial {
    private Long id;
    private String kind;
    private Long authorId;
    private String authorName;
    private Long teamId;
    private String teamName;
    private String title;
    private String content;
    private String eventTime;
    private String eventLocation;
    private String eventPeople;
    private String eventDescription;
    private String imageUrls;
    private String submissionKey;
    private String submissionHash;
    private String status;
    private Integer version;
    private Long decidedBy;
    private LocalDateTime decidedTime;
    private LocalDateTime submittedTime;
}
