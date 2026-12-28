package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO.TrendItem;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.entity.vo.DashboardStatsVO;
import cn.edu.hebtu.publicity.mapper.DashboardMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IDashboardService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements IDashboardService {

    private static final int DEFAULT_DAYS = 7;
    private static final int MAX_DAYS = 365;
    private static final DateTimeFormatter REQUEST_DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter TREND_LABEL_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");

    private final DashboardMapper dashboardMapper;
    private final PermissionService permissionService;

    @Override
    public DashboardStatsVO getStats(Integer days) {
        permissionService.requirePermission("dashboard:view");
        int safeDays = days == null || days < 1 ? DEFAULT_DAYS : Math.min(days, MAX_DAYS);
        LocalDate endDate = LocalDate.now().plusDays(1);
        LocalDate startDate = endDate.minusDays(safeDays);
        return buildStats(startDate.atStartOfDay(), endDate.atStartOfDay());
    }

    @Override
    public DashboardStatsVO getStats(String startDate, String endDate) {
        permissionService.requirePermission("dashboard:view");
        if (isBlank(startDate) || isBlank(endDate)) {
            return getStats(DEFAULT_DAYS);
        }
        LocalDate start = parseDate(startDate, "开始日期格式不正确");
        LocalDate end = parseDate(endDate, "结束日期格式不正确");
        if (end.isBefore(start)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "结束日期不能早于开始日期");
        }
        long days = ChronoUnit.DAYS.between(start, end) + 1;
        if (days > MAX_DAYS) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "统计区间不能超过 365 天");
        }
        return buildStats(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    }

    private DashboardStatsVO buildStats(LocalDateTime startTime, LocalDateTime endTime) {
        long articleTotal = dashboardMapper.countArticles(startTime, endTime);
        long passedArticles = dashboardMapper.countPassedArticles(startTime, endTime);
        long viewTotal = dashboardMapper.sumViews(startTime, endTime);
        long likeTotal = dashboardMapper.sumLikes(startTime, endTime);
        long commentTotal = dashboardMapper.sumComments(startTime, endTime);
        long favoriteTotal = dashboardMapper.sumFavorites(startTime, endTime);
        long shareTotal = dashboardMapper.sumShares(startTime, endTime);
        double passRate = calculatePassRate(passedArticles, articleTotal);

        long periodDays = ChronoUnit.DAYS.between(startTime.toLocalDate(), endTime.toLocalDate());
        LocalDateTime previousEnd = startTime;
        LocalDateTime previousStart = startTime.minusDays(periodDays);
        long previousArticleTotal = dashboardMapper.countArticles(previousStart, previousEnd);
        double previousPassRate = calculatePassRate(
            dashboardMapper.countPassedArticles(previousStart, previousEnd),
            previousArticleTotal
        );
        long previousViewTotal = dashboardMapper.sumViews(previousStart, previousEnd);
        long previousInteractionTotal = dashboardMapper.sumLikes(previousStart, previousEnd)
            + dashboardMapper.sumComments(previousStart, previousEnd)
            + dashboardMapper.sumFavorites(previousStart, previousEnd)
            + dashboardMapper.sumShares(previousStart, previousEnd);
        long interactionTotal = likeTotal + commentTotal + favoriteTotal + shareTotal;

        return DashboardStatsVO.builder()
            .articleTotal(articleTotal)
            .approvedArticleTotal(passedArticles)
            .teamTotal(dashboardMapper.countTeams())
            .coveredSchoolTotal(dashboardMapper.countCoveredSchools())
            .userTotal(dashboardMapper.countUsers())
            .pdfTotal(dashboardMapper.countPdfs(startTime, endTime))
            .viewTotal(viewTotal)
            .likeTotal(likeTotal)
            .commentTotal(commentTotal)
            .favoriteTotal(favoriteTotal)
            .shareTotal(shareTotal)
            .auditPassRate(Math.round(passRate * 10) / 10.0)
            .articleTotalChange(calculateChangeRate(articleTotal, previousArticleTotal))
            .auditPassRateChange(Math.round((passRate - previousPassRate) * 10) / 10.0)
            .viewTotalChange(calculateChangeRate(viewTotal, previousViewTotal))
            .interactionTotalChange(calculateChangeRate(interactionTotal, previousInteractionTotal))
            .articleTrend(fillTrend(startTime.toLocalDate(), endTime.toLocalDate().minusDays(1),
                dashboardMapper.selectArticleTrend(startTime, endTime)))
            .statusDistribution(dashboardMapper.selectStatusDistribution(startTime, endTime))
            .teamRanking(dashboardMapper.selectTeamRanking(startTime, endTime))
            .hotArticles(dashboardMapper.selectHotArticles(startTime, endTime))
            .build();
    }

    private LocalDate parseDate(String value, String message) {
        try {
            return LocalDate.parse(value, REQUEST_DATE_FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(ResultCode.BAD_REQUEST, message);
        }
    }

    private double calculatePassRate(long passedArticles, long articleTotal) {
        return articleTotal == 0 ? 0 : passedArticles * 100.0 / articleTotal;
    }

    private double calculateChangeRate(long current, long previous) {
        if (previous == 0) {
            return current == 0 ? 0 : 100;
        }
        return Math.round((current - previous) * 1000.0 / previous) / 10.0;
    }

    private List<TrendItem> fillTrend(LocalDate startDate, LocalDate endDate, List<TrendItem> rawTrend) {
        Map<String, Long> trendMap = rawTrend.stream()
            .collect(Collectors.toMap(TrendItem::getLabel, TrendItem::getValue));
        return startDate.datesUntil(endDate.plusDays(1))
            .map(date -> {
                String label = date.format(TREND_LABEL_FORMATTER);
                return TrendItem.builder()
                    .label(label)
                    .value(trendMap.getOrDefault(label, 0L))
                    .build();
            })
            .toList();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
