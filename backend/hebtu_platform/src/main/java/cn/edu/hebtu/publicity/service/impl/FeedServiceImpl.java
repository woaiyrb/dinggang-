package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.FeedArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.FeedMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IFeedService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 实习动态服务实现。
 */
@Service
@RequiredArgsConstructor
public class FeedServiceImpl implements IFeedService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> ALLOWED_SORTS = Set.of("all", "recommend", "latest", "likes", "hot");

    private static final Set<String> ALLOWED_TIME_RANGES = Set.of("all", "week", "month", "half_year", "year");

    private final FeedMapper feedMapper;

    @Override
    public PageVO<FeedArticleVO> listFeed(Integer pageNo,
                                          Integer pageSize,
                                          Long teamId,
                                          Long authorId,
                                          Long categoryId,
                                          String sort,
                                          String timeRange,
                                          Long currentUserId) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;
        String safeSort = normalizeSort(sort);
        LocalDateTime startTime = resolveStartTime(timeRange);

        List<FeedArticleVO> items = feedMapper.selectPage(
                teamId,
                authorId,
                categoryId,
                startTime,
                currentUserId,
                safeSort,
                offset,
                safePageSize
        );
        Long total = feedMapper.selectCount(teamId, authorId, categoryId, startTime);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<FeedArticleVO> listFavorites(Integer pageNo,
                                               Integer pageSize,
                                               String sort,
                                               Long currentUserId) {
        requireUserId(currentUserId);

        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;
        String safeSort = normalizeFavoriteSort(sort);

        List<FeedArticleVO> items = feedMapper.selectFavoritePage(currentUserId, safeSort, offset, safePageSize);
        Long total = feedMapper.selectFavoriteCount(currentUserId);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<FeedArticleVO> listLikes(Integer pageNo,
                                           Integer pageSize,
                                           Long currentUserId) {
        requireUserId(currentUserId);

        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;

        List<FeedArticleVO> items = feedMapper.selectLikePage(currentUserId, offset, safePageSize);
        Long total = feedMapper.selectLikeCount(currentUserId);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<FeedArticleVO> listHistory(Integer pageNo,
                                             Integer pageSize,
                                             Long currentUserId) {
        requireUserId(currentUserId);

        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;

        List<FeedArticleVO> items = feedMapper.selectHistoryPage(currentUserId, offset, safePageSize);
        Long total = feedMapper.selectHistoryCount(currentUserId);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    private String normalizeSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "recommend";
        }

        String cleanSort = sort.trim();
        if ("recommend".equals(cleanSort)) {
            return "all";
        }
        if ("hot".equals(cleanSort)) {
            return "likes";
        }
        if (!ALLOWED_SORTS.contains(cleanSort)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "排序方式不正确");
        }

        return cleanSort;
    }

    private void requireUserId(Long currentUserId) {
        if (currentUserId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "当前用户不能为空");
        }
    }

    private String normalizeFavoriteSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return "favorite_time";
        }
        String cleanSort = sort.trim();
        if (!Set.of("favorite_time", "latest", "views", "likes", "comments", "favorites").contains(cleanSort)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "排序方式不正确");
        }
        return cleanSort;
    }

    private LocalDateTime resolveStartTime(String timeRange) {
        if (timeRange == null || timeRange.isBlank()) {
            return null;
        }

        String cleanTimeRange = timeRange.trim();
        if (!ALLOWED_TIME_RANGES.contains(cleanTimeRange)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "时间范围不正确");
        }
        if ("week".equals(cleanTimeRange)) {
            return LocalDateTime.now().minusWeeks(1);
        }
        if ("month".equals(cleanTimeRange)) {
            return LocalDateTime.now().minusMonths(1);
        }
        if ("half_year".equals(cleanTimeRange)) return LocalDateTime.now().minusMonths(6);
        if ("year".equals(cleanTimeRange)) return LocalDateTime.now().minusYears(1);
        return null;
    }
}
