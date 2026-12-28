package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.FeedArticleVO;
import cn.edu.hebtu.publicity.entity.vo.HomeCarouselSlideVO;
import cn.edu.hebtu.publicity.entity.vo.HomeStatVO;
import cn.edu.hebtu.publicity.entity.vo.UserHomeVO;
import cn.edu.hebtu.publicity.mapper.SystemSettingMapper;
import cn.edu.hebtu.publicity.mapper.UserHomeMapper;
import cn.edu.hebtu.publicity.service.IUserHomeService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class UserHomeServiceImpl implements IUserHomeService {

    private static final String CAROUSEL_SETTING_KEY = "site.carousel.slides";

    private final UserHomeMapper userHomeMapper;
    private final SystemSettingMapper systemSettingMapper;
    private final ObjectMapper objectMapper;

    @Override
    public UserHomeVO getHome(Long currentUserId, String period) {
        LocalDate firstDayOfThisMonth = LocalDate.now().withDayOfMonth(1);
        LocalDate firstDayOfNextMonth = firstDayOfThisMonth.plusMonths(1);
        LocalDate firstDayOfLastMonth = firstDayOfThisMonth.minusMonths(1);
        LocalDateTime lastMonthStart = LocalDateTime.now().minusMonths(1);

        LocalDateTime thisMonthStart = firstDayOfThisMonth.atStartOfDay();
        LocalDateTime nextMonthStart = firstDayOfNextMonth.atStartOfDay();
        LocalDateTime previousMonthStart = firstDayOfLastMonth.atStartOfDay();

        List<HomeStatVO> stats = List.of(
            buildStat(
                "实习团队数",
                userHomeMapper.countActiveTeams(),
                "支",
                calculateDelta(
                    userHomeMapper.countActiveTeamsBetween(thisMonthStart, nextMonthStart),
                    userHomeMapper.countActiveTeamsBetween(previousMonthStart, thisMonthStart)
                ),
                "UserFilled",
                "#2ecc71",
                "#e8f8ef"
            ),
            buildStat(
                "累计投稿数",
                userHomeMapper.countArticles(),
                "篇",
                calculateDelta(
                    userHomeMapper.countArticlesBetween(thisMonthStart, nextMonthStart),
                    userHomeMapper.countArticlesBetween(previousMonthStart, thisMonthStart)
                ),
                "Document",
                "#f39c12",
                "#fef5e7"
            ),
            buildStat(
                "覆盖学校数",
                userHomeMapper.countCoveredSchools(),
                "所",
                calculateDelta(
                    userHomeMapper.countCoveredSchoolsBetween(thisMonthStart, nextMonthStart),
                    userHomeMapper.countCoveredSchoolsBetween(previousMonthStart, thisMonthStart)
                ),
                "School",
                "#3498db",
                "#ebf5fb"
            )
        );

        List<FeedArticleVO> hotPosts = userHomeMapper.selectHotPosts(lastMonthStart, currentUserId, 10);

        return UserHomeVO.builder()
            .stats(stats)
            .carouselSlides(loadCarouselSlides())
            .latestPosts(userHomeMapper.selectLatestPosts(lastMonthStart, currentUserId, 6))
            .hotPosts(hotPosts)
            .hotTags(hotPosts.stream().map(FeedArticleVO::getTitle).toList())
            .notices(userHomeMapper.selectHomeNotices(5))
            .featuredTeams(userHomeMapper.selectFeaturedTeams(3))
            .teamRanking(userHomeMapper.selectTeamRanking(resolvePeriodStart(period)))
            .build();
    }

    private LocalDateTime resolvePeriodStart(String period) {
        LocalDate today = LocalDate.now();
        if ("week".equalsIgnoreCase(period)) {
            return today.minusDays(6).atStartOfDay();
        }
        if ("semester".equalsIgnoreCase(period)) {
            int month = today.getMonthValue();
            int semesterStartMonth = month >= 9 || month <= 1 ? 9 : 2;
            int year = month <= 1 ? today.getYear() - 1 : today.getYear();
            return LocalDate.of(year, semesterStartMonth, 1).atStartOfDay();
        }
        return today.withDayOfMonth(1).atStartOfDay();
    }

    private HomeStatVO buildStat(String label,
                                 long total,
                                 String unit,
                                 long trend,
                                 String icon,
                                 String color,
                                 String bg) {
        return HomeStatVO.builder()
            .label(label)
            .value(NumberFormat.getIntegerInstance().format(total) + " " + unit)
            .trend(trend)
            .icon(icon)
            .color(color)
            .bg(bg)
            .build();
    }

    private long calculateDelta(long current, long previous) {
        return current - previous;
    }

    private List<HomeCarouselSlideVO> loadCarouselSlides() {
        String settingValue = systemSettingMapper.selectValueByKey(CAROUSEL_SETTING_KEY);
        if (!StringUtils.hasText(settingValue)) {
            return Collections.emptyList();
        }
        try {
            List<HomeCarouselSlideVO> slides = objectMapper.readValue(
                settingValue,
                new TypeReference<List<HomeCarouselSlideVO>>() {
                }
            );
            return slides.stream()
                .filter(slide -> Boolean.TRUE.equals(slide.getEnabled()))
                .filter(slide -> StringUtils.hasText(slide.getImageUrl()))
                .sorted(Comparator.comparing(
                    slide -> slide.getSortNo() == null ? Integer.MAX_VALUE : slide.getSortNo()
                ))
                .toList();
        } catch (Exception ignored) {
            return Collections.emptyList();
        }
    }
}
