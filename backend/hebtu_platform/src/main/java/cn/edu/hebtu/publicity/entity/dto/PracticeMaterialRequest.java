package cn.edu.hebtu.publicity.entity.dto;

import java.util.List;
import lombok.Data;

@Data
public class PracticeMaterialRequest {
    private String kind;
    private String title;
    private String content;
    private String eventTime;
    private String eventLocation;
    private String eventPeople;
    private String eventDescription;
    private Long teamId;
    private List<String> imageUrls;
    private String submissionKey;
}
