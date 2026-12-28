package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.SensitiveWordRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.pojo.SensitiveWord;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.SensitiveWordVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.SensitiveWordMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ISensitiveWordService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 敏感词管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class SensitiveWordServiceImpl implements ISensitiveWordService {

    private static final int DEFAULT_STATUS = 1;
    private static final int DEFAULT_PAGE_NO = 1;
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 50;

    private final SensitiveWordMapper sensitiveWordMapper;

    private final PermissionService permissionService;

    @Override
    public PageVO<SensitiveWordVO> pageSensitiveWords(Integer pageNo, Integer pageSize, String keyword, Integer status) {
        permissionService.requirePermission("sensitive_word:view");
        int safePageNo = pageNo == null || pageNo < 1 ? DEFAULT_PAGE_NO : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        Integer safeStatus = normalizeStatus(status);
        String safeKeyword = normalizeText(keyword);
        int offset = (safePageNo - 1) * safePageSize;

        long total = sensitiveWordMapper.countPage(safeKeyword, safeStatus);
        List<SensitiveWordVO> items = total == 0
            ? List.of()
            : sensitiveWordMapper.selectPage(safeKeyword, safeStatus, offset, safePageSize);
        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    @Override
    public Long createSensitiveWord(SensitiveWordRequest request) {
        permissionService.requirePermission("sensitive_word:create");
        validateRequest(request, null);
        SensitiveWord sensitiveWord = buildSensitiveWord(null, request);
        sensitiveWordMapper.insert(sensitiveWord);
        return sensitiveWord.getId();
    }

    @Override
    public void updateSensitiveWord(Long wordId, SensitiveWordRequest request) {
        permissionService.requirePermission("sensitive_word:update");
        requireId(wordId, "敏感词 ID 不能为空");
        if (sensitiveWordMapper.selectById(wordId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "敏感词不存在");
        }
        validateRequest(request, wordId);
        sensitiveWordMapper.update(buildSensitiveWord(wordId, request));
    }

    @Override
    public void updateSensitiveWordStatus(Long wordId, StatusRequest request) {
        permissionService.requirePermission("sensitive_word:update");
        requireId(wordId, "敏感词 ID 不能为空");
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status request cannot be null");
        }
        Integer status = normalizeStatus(request.getStatus());
        if (status == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status cannot be null");
        }
        if (sensitiveWordMapper.updateStatus(wordId, status) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "敏感词不存在");
        }
    }

    @Override
    public void updateAllSensitiveWordStatus(StatusRequest request) {
        permissionService.requirePermission("sensitive_word:update");
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status request cannot be null");
        }
        Integer status = normalizeStatus(request.getStatus());
        if (status == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status cannot be null");
        }
        sensitiveWordMapper.updateAllStatus(status);
    }

    @Override
    public void deleteSensitiveWord(Long wordId) {
        permissionService.requirePermission("sensitive_word:delete");
        requireId(wordId, "敏感词 ID 不能为空");
        if (sensitiveWordMapper.disable(wordId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "敏感词不存在");
        }
    }

    private SensitiveWord buildSensitiveWord(Long wordId, SensitiveWordRequest request) {
        SensitiveWord sensitiveWord = new SensitiveWord();
        sensitiveWord.setId(wordId);
        sensitiveWord.setWord(request.getWord().trim());
        sensitiveWord.setReplacement(normalizeText(request.getReplacement()));
        sensitiveWord.setStatus(request.getStatus() == null ? DEFAULT_STATUS : normalizeStatus(request.getStatus()));
        return sensitiveWord;
    }

    private void validateRequest(SensitiveWordRequest request, Long excludeId) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "敏感词参数不能为空");
        }
        if (!StringUtils.hasText(request.getWord())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "敏感词不能为空");
        }
        if (request.getWord().trim().length() > 1000) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "规则内容不能超过 1000 字");
        }
        if (StringUtils.hasText(request.getReplacement()) && request.getReplacement().trim().length() > 1000) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "修改建议不能超过 1000 字");
        }
        Integer status = request.getStatus() == null ? DEFAULT_STATUS : request.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
        if (sensitiveWordMapper.countByWord(request.getWord().trim(), excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "敏感词已存在");
        }
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, message);
        }
    }

    private String normalizeText(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return text.trim();
    }

    private Integer normalizeStatus(Integer status) {
        if (status == null) {
            return null;
        }
        if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
        return status;
    }
}
