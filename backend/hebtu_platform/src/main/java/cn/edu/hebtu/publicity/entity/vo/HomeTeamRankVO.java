package cn.edu.hebtu.publicity.entity.vo;

import lombok.Data;

/**
 * 用户端首页分队排名数据。
 */
@Data
public class HomeTeamRankVO {

    private Long teamId;

    private String teamName;

    private String region;

    private String schoolName;

    private Long articleCount;

    private Long approvedCount;

    private Long likeCount;

    private Long commentCount;

    private Long shareCount;

    private String avatarUrl;
}
