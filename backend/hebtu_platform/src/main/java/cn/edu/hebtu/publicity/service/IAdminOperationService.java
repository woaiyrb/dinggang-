package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.OperationLogVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import org.springframework.core.io.Resource;

/**
 * 后台运营接口服务。
 */
public interface IAdminOperationService {

    PageVO<OperationLogVO> pageLogs(Integer pageNo, Integer pageSize, String keyword);

    Resource exportArticles();

    Resource exportAudits();
}
