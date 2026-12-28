package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.SensitiveWordRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.SensitiveWordVO;

/**
 * 敏感词管理服务。
 */
public interface ISensitiveWordService {

    PageVO<SensitiveWordVO> pageSensitiveWords(Integer pageNo, Integer pageSize, String keyword, Integer status);

    Long createSensitiveWord(SensitiveWordRequest request);

    void updateSensitiveWord(Long wordId, SensitiveWordRequest request);

    void updateSensitiveWordStatus(Long wordId, StatusRequest request);

    void updateAllSensitiveWordStatus(StatusRequest request);

    void deleteSensitiveWord(Long wordId);
}
