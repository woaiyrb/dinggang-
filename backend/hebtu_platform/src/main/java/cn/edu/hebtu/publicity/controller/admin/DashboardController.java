package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.StatusItem;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.TeamRankItem;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.TrendItem;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.IDashboardService;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final IDashboardService dashboardService;

    @GetMapping("/stats")
    public Result<DashboardStatsVO> stats(
        @RequestParam(value = "days", required = false) Integer days,
        @RequestParam(value = "period", required = false) String period
    ) {
        return Result.success(dashboardService.getStats(resolveDays(days, period)));
    }

    @GetMapping("/overview")
    public Result<DashboardStatsVO> overview(
        @RequestParam(value = "start_date", required = false) String startDate,
        @RequestParam(value = "end_date", required = false) String endDate
    ) {
        return Result.success(dashboardService.getStats(startDate, endDate));
    }

    @GetMapping("/article-trends")
    public Result<List<TrendItem>> articleTrends(
        @RequestParam(value = "days", required = false) Integer days,
        @RequestParam(value = "period", required = false) String period
    ) {
        return Result.success(dashboardService.getStats(resolveDays(days, period)).getArticleTrend());
    }

    @GetMapping("/audit-stats")
    public Result<Map<String, Object>> auditStats(
        @RequestParam(value = "days", required = false) Integer days,
        @RequestParam(value = "period", required = false) String period
    ) {
        DashboardStatsVO stats = dashboardService.getStats(resolveDays(days, period));
        return Result.success(Map.of(
            "audit_pass_rate", stats.getAuditPassRate(),
            "audit_pass_rate_change", stats.getAuditPassRateChange(),
            "status_distribution", stats.getStatusDistribution()
        ));
    }

    @GetMapping("/interaction-stats")
    public Result<Map<String, Object>> interactionStats(
        @RequestParam(value = "days", required = false) Integer days,
        @RequestParam(value = "period", required = false) String period
    ) {
        DashboardStatsVO stats = dashboardService.getStats(resolveDays(days, period));
        return Result.success(Map.of(
            "view_total", stats.getViewTotal(),
            "like_total", stats.getLikeTotal(),
            "comment_total", stats.getCommentTotal(),
            "favorite_total", stats.getFavoriteTotal(),
            "share_total", stats.getShareTotal(),
            "interaction_total_change", stats.getInteractionTotalChange(),
            "hot_articles", stats.getHotArticles()
        ));
    }

    @GetMapping("/team-ranking")
    public Result<List<TeamRankItem>> teamRanking(
        @RequestParam(value = "days", required = false) Integer days,
        @RequestParam(value = "period", required = false) String period
    ) {
        return Result.success(dashboardService.getStats(resolveDays(days, period)).getTeamRanking());
    }

    private Integer resolveDays(Integer days, String period) {
        if (days != null) {
            return days;
        }
        if ("week".equalsIgnoreCase(period)) {
            return 7;
        }
        if ("month".equalsIgnoreCase(period)) {
            return 30;
        }
        if ("semester".equalsIgnoreCase(period)) {
            return 180;
        }
        return null;
    }
}
