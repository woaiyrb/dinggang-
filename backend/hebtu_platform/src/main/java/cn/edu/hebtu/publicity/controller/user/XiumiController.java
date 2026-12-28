package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.dto.XiumiCallbackRequest;
import cn.edu.hebtu.publicity.entity.vo.XiumiBindUrlVO;
import cn.edu.hebtu.publicity.entity.vo.XiumiSessionVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.XiumiService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 秀米编辑接入接口。
 */
@RestController
@RequestMapping("/user/xiumi")
@RequiredArgsConstructor
public class XiumiController {

    private final XiumiService xiumiService;

    @PostMapping("/bind-url")
    public Result<XiumiBindUrlVO> getBindUrl() {
        return Result.success(xiumiService.getBindUrl());
    }

    @PostMapping("/articles/{article_id}/session")
    public Result<XiumiSessionVO> createSession(@PathVariable("article_id") Long articleId) {
        return Result.success(xiumiService.createSession(articleId));
    }

    @PostMapping("/callback")
    public Result<Void> callback(@RequestBody XiumiCallbackRequest request) {
        xiumiService.handleCallback(request);
        return Result.success();
    }
}
