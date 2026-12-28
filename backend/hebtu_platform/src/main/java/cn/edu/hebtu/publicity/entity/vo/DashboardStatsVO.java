package cn.edu.hebtu.publicity.entity.vo;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
public class DashboardStatsVO {

    private Long articleTotal;

    private Long approvedArticleTotal;

    private Long teamTotal;

    private Long coveredSchoolTotal;

    private Long userTotal;

    private Long pdfTotal;

    private Long viewTotal;

    private Long likeTotal;

    private Long commentTotal;

    private Long favoriteTotal;

    private Long shareTotal;

    private Double auditPassRate;

    private Double articleTotalChange;

    private Double auditPassRateChange;

    private Double viewTotalChange;

    private Double interactionTotalChange;

    private List<TrendItem> articleTrend;

    private List<StatusItem> statusDistribution;

    private List<TeamRankItem> teamRanking;

    private List<ArticleRankItem> hotArticles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendItem {
        private String label;
        private Long value;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusItem {
        private Integer status;
        private String label;
        private Long value;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TeamRankItem {
        private Long teamId;
        private String teamName;
        private String region;
        private String schoolName;
        private Long articleCount;
        private Long approvedCount;
        private Long publishedCount;
        private Long viewCount;
        private Long likeCount;
        private Long commentCount;
        private Long shareCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ArticleRankItem {
        private Long articleId;
        private String title;
        private Long teamId;
        private String teamName;
        private Long viewCount;
        private Long interactionCount;
    }
}
