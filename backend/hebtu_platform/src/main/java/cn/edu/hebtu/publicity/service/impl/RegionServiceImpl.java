package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.RegionRequest;
import cn.edu.hebtu.publicity.entity.pojo.SysRegion;
import cn.edu.hebtu.publicity.entity.vo.RegionVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.RegionMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IRegionService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 区域管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class RegionServiceImpl implements IRegionService {

    private static final int DEFAULT_STATUS = 1;

    private final RegionMapper regionMapper;

    private final PermissionService permissionService;

    /**
     * 查询全部区域。
     *
     * @return 区域列表
     */
    @Override
    public List<RegionVO> listRegions() {
        permissionService.requirePermission("region:view");
        return regionMapper.selectAll();
    }

    /**
     * 查询启用区域选项。
     *
     * @return 区域列表
     */
    @Override
    public List<RegionVO> listRegionOptions() {
        return regionMapper.selectActiveOptions();
    }

    /**
     * 创建区域。
     *
     * @param request 区域请求
     * @return 区域 ID
     */
    @Override
    public Long createRegion(RegionRequest request) {
        permissionService.requirePermission("region:create");
        validateRegionRequest(request, null);
        SysRegion region = buildRegion(null, request);
        regionMapper.insert(region);
        return region.getId();
    }

    /**
     * 修改区域。
     *
     * @param regionId 区域 ID
     * @param request 区域请求
     */
    @Override
    public void updateRegion(Long regionId, RegionRequest request) {
        permissionService.requirePermission("region:update");
        requireId(regionId, "区域 ID 不能为空");
        if (regionMapper.selectById(regionId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "区域不存在");
        }
        validateRegionRequest(request, regionId);
        regionMapper.update(buildRegion(regionId, request));
    }

    /**
     * 删除区域。
     *
     * @param regionId 区域 ID
     */
    @Override
    public void deleteRegion(Long regionId) {
        permissionService.requirePermission("region:delete");
        requireId(regionId, "区域 ID 不能为空");
        if (regionMapper.disable(regionId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "区域不存在");
        }
    }

    private SysRegion buildRegion(Long regionId, RegionRequest request) {
        SysRegion region = new SysRegion();
        region.setId(regionId);
        region.setRegionCode(resolveRegionCode(request));
        region.setRegionName(request.getRegionName().trim());
        region.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        region.setStatus(request.getStatus() == null ? DEFAULT_STATUS : request.getStatus());
        return region;
    }

    private void validateRegionRequest(RegionRequest request, Long excludeId) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "区域参数不能为空");
        }
        if (!StringUtils.hasText(request.getRegionName())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "区域名称不能为空");
        }
        Integer status = request.getStatus() == null ? DEFAULT_STATUS : request.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
        if (regionMapper.countByName(request.getRegionName().trim(), excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "区域名称已存在");
        }
    }

    private String resolveRegionCode(RegionRequest request) {
        if (StringUtils.hasText(request.getRegionCode())) {
            return request.getRegionCode().trim();
        }
        return request.getRegionName().trim();
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, message);
        }
    }
}
