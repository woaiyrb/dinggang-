package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.ContentCheckRequest;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;

public interface ContentGuardService {

    ContentCheckResult check(ContentCheckRequest request);

    ContentCheckResult checkLocal(ContentCheckRequest request);

    ContentCheckResult checkBasic(ContentCheckRequest request);

    String buildReviewText(ContentCheckRequest request);
}
