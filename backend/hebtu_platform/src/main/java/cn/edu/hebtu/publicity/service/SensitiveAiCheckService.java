package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.ContentCheckIssueVO;
import java.util.List;

public interface SensitiveAiCheckService {

    List<ContentCheckIssueVO> check(String text);
}
