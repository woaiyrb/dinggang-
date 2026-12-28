package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.Data;

/**
 * 分队展示对象。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class TeamVO {

    private Long id;

    private String teamName;

    private String avatarUrl;

    private Long regionId;

    private String region;

    private String schoolName;

    private String bannerUrl;

    private String coverUrl;

    private String intro;

    private Long instructorId;

    private String instructorName;

    private Integer sortOrder;

    private Integer status;

    private Integer isFeatured;

    private String featuredImageUrl;
}
