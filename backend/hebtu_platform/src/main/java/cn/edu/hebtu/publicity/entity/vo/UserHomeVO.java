package cn.edu.hebtu.publicity.entity.vo;

import java.util.Collections;
import java.util.List;
import lombok.Builder;
import lombok.Data;

/**
 * 用户端首页聚合数据。
 */
@Data
@Builder
public class UserHomeVO {

    private List<HomeStatVO> stats;

    @Builder.Default
    private List<HomeCarouselSlideVO> carouselSlides = Collections.emptyList();

    @Builder.Default
    private List<FeedArticleVO> latestPosts = Collections.emptyList();

    @Builder.Default
    private List<String> hotTags = Collections.emptyList();

    @Builder.Default
    private List<FeedArticleVO> hotPosts = Collections.emptyList();

    @Builder.Default
    private List<HomeNoticeVO> notices = Collections.emptyList();

    @Builder.Default
    private List<HomeFeaturedTeamVO> featuredTeams = Collections.emptyList();

    @Builder.Default
    private List<HomeTeamRankVO> teamRanking = Collections.emptyList();
}
