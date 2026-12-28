package cn.edu.hebtu.publicity.entity.vo;

import lombok.Data;

/**
 * 用户端首页轮播图配置。
 */
@Data
public class HomeCarouselSlideVO {

    private String title;

    private String subtitle;

    private String imageUrl;

    private Integer sortNo;

    private Boolean enabled;
}
