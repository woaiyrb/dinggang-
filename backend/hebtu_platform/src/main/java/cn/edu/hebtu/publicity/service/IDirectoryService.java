package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.DirectoryVO;

/**
 * 基础字典聚合服务。
 */
public interface IDirectoryService {

    /**
     * 查询基础字典。
     *
     * @return 基础字典
     */
    DirectoryVO getDirectories();
}
