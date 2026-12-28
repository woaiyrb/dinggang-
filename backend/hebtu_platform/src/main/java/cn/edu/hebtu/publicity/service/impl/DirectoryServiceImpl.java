package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.DirectoryVO;
import cn.edu.hebtu.publicity.mapper.CategoryMapper;
import cn.edu.hebtu.publicity.mapper.RegionMapper;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.service.IDirectoryService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 基础字典聚合服务实现。
 */
@Service
@RequiredArgsConstructor
public class DirectoryServiceImpl implements IDirectoryService {

    private final RoleMapper roleMapper;

    private final TeamMapper teamMapper;

    private final RegionMapper regionMapper;

    private final CategoryMapper categoryMapper;

    private final PermissionService permissionService;

    /**
     * 查询基础字典。
     *
     * @return 基础字典
     */
    @Override
    public DirectoryVO getDirectories() {
        permissionService.requirePermission("directory:view");
        return DirectoryVO.builder()
            .roles(roleMapper.selectAll())
            .teams(teamMapper.selectActiveOptions())
            .regions(regionMapper.selectActiveOptions())
            .categories(categoryMapper.selectActiveOptions())
            .build();
    }
}
