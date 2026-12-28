package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class TeamImageVO {

    private Long id;

    private String url;

    private String fileName;

    private String fileType;

    private Long fileSize;

    private LocalDateTime gmtCreate;
}
