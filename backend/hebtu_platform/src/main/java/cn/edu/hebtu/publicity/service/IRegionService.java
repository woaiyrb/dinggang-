package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.RegionRequest;
import cn.edu.hebtu.publicity.entity.vo.RegionVO;
import java.util.List;

/**
 * 区域管理服务。
 */
public interface IRegionService {

    /**
     * 查询全部区域。
     *
     * @return 区域列表
     */
    List<RegionVO> listRegions();

    /**
     * 查询启用区域选项。
     *
     * @return 区域列表
     */
    List<RegionVO> listRegionOptions();

    /**
     * 创建区域。
     *
     * @param request 区域请求
     * @return 区域 ID
     */
    Long createRegion(RegionRequest request);

    /**
     * 修改区域。
     *
     * @param regionId 区域 ID
     * @param request 区域请求
     */
    void updateRegion(Long regionId, RegionRequest request);

    /**
     * 删除区域。
     *
     * @param regionId 区域 ID
     */
    void deleteRegion(Long regionId);
}
