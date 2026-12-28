package cn.edu.hebtu.publicity.entity.vo;

import lombok.Data;

/**
 * 用户端首页优秀团队展示卡片。
 */
@Data
public class HomeFeaturedTeamVO {

    private Long id;

    private String name;

    private String region;

    private String period;

    private String description;

    private String imageUrl;

    private Long articleCount;

    private Long likeCount;
}
