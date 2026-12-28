package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.FeedArticleVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;

/**
 * 实习动态服务接口。
 */
public interface IFeedService {

    /**
     * 分页查询实习动态。
     */
    PageVO<FeedArticleVO> listFeed(Integer pageNo,
                                   Integer pageSize,
                                   Long teamId,
                                   Long authorId,
                                   Long categoryId,
                                   String sort,
                                   String timeRange,
                                   Long currentUserId);

    PageVO<FeedArticleVO> listFavorites(Integer pageNo,
                                        Integer pageSize,
                                        String sort,
                                        Long currentUserId);

    PageVO<FeedArticleVO> listLikes(Integer pageNo,
                                    Integer pageSize,
                                    Long currentUserId);

    PageVO<FeedArticleVO> listHistory(Integer pageNo,
                                      Integer pageSize,
                                      Long currentUserId);
}
