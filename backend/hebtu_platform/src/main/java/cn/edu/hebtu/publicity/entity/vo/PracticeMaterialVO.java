package cn.edu.hebtu.publicity.entity.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

@Data
public class PracticeMaterialVO {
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
    private List<String> imageUrls;
    private String status;
    private Integer version;
    private Long decidedBy;
    private LocalDateTime decidedTime;
    private LocalDateTime submittedTime;
}
