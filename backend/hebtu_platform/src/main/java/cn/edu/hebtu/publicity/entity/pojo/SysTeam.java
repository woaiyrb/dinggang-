package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

/**
 * 分队表实体。
 */
@Data
public class SysTeam {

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

    private Integer sortOrder;

    private Integer status;

    private Integer isFeatured;

    private String featuredImageUrl;
}
