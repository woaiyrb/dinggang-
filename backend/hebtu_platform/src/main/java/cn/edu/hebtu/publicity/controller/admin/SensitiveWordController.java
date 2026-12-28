package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.SensitiveWordRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.SensitiveWordVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ISensitiveWordService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端敏感词接口。
 */
@RestController
@RequestMapping("/admin/sensitive-words")
@RequiredArgsConstructor
@Validated
public class SensitiveWordController {

    private final ISensitiveWordService sensitiveWordService;

    @GetMapping
    public Result<PageVO<SensitiveWordVO>> listSensitiveWords(
        @RequestParam(name = "page_no", required = false) Integer pageNo,
        @RequestParam(name = "page_size", required = false) Integer pageSize,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "status", required = false) Integer status
    ) {
        return Result.success(sensitiveWordService.pageSensitiveWords(pageNo, pageSize, keyword, status));
    }

    @PostMapping
    public Result<IdResponseVO> createSensitiveWord(@RequestBody SensitiveWordRequest request) {
        return Result.success(new IdResponseVO(sensitiveWordService.createSensitiveWord(request)));
    }

    @PatchMapping("/{word_id}")
    public Result<Void> updateSensitiveWord(
        @PathVariable("word_id") Long wordId,
        @RequestBody SensitiveWordRequest request
    ) {
        sensitiveWordService.updateSensitiveWord(wordId, request);
        return Result.success();
    }

    @PostMapping("/{word_id}/update")
    public Result<Void> updateSensitiveWordViaPost(
        @PathVariable("word_id") Long wordId,
        @RequestBody SensitiveWordRequest request
    ) {
        return updateSensitiveWord(wordId, request);
    }

    @PatchMapping("/{word_id}/status")
    public Result<Void> updateSensitiveWordStatus(
        @PathVariable("word_id") Long wordId,
        @RequestBody StatusRequest request
    ) {
        sensitiveWordService.updateSensitiveWordStatus(wordId, request);
        return Result.success();
    }

    @PostMapping("/{word_id}/status/update")
    public Result<Void> updateSensitiveWordStatusViaPost(
        @PathVariable("word_id") Long wordId,
        @RequestBody StatusRequest request
    ) {
        return updateSensitiveWordStatus(wordId, request);
    }

    @PatchMapping("/status")
    public Result<Void> updateAllSensitiveWordStatus(@RequestBody StatusRequest request) {
        sensitiveWordService.updateAllSensitiveWordStatus(request);
        return Result.success();
    }

    @PostMapping("/status/update")
    public Result<Void> updateAllSensitiveWordStatusViaPost(@RequestBody StatusRequest request) {
        return updateAllSensitiveWordStatus(request);
    }

    @DeleteMapping("/{word_id}")
    public Result<Void> deleteSensitiveWord(@PathVariable("word_id") Long wordId) {
        sensitiveWordService.deleteSensitiveWord(wordId);
        return Result.success();
    }

    @PostMapping("/{word_id}/delete")
    public Result<Void> deleteSensitiveWordViaPost(@PathVariable("word_id") Long wordId) {
        return deleteSensitiveWord(wordId);
    }
}
