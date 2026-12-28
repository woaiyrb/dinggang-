package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.dto.CategoryRequest;
import cn.edu.hebtu.publicity.entity.pojo.BusCategory;
import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.CategoryMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.ICategoryService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 分类管理服务实现。
 */
@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements ICategoryService {

    private static final int DEFAULT_STATUS = 1;

    private final CategoryMapper categoryMapper;
    private final ArticleMapper articleMapper;

    private final PermissionService permissionService;

    /**
     * 查询全部分类。
     *
     * @return 分类列表
     */
    @Override
    public List<CategoryVO> listCategories() {
        permissionService.requirePermission("category:view");
        return categoryMapper.selectAll();
    }

    /**
     * 查询启用分类选项。
     *
     * @return 分类列表
     */
    @Override
    public List<CategoryVO> listCategoryOptions() {
        return categoryMapper.selectActiveOptions();
    }

    /**
     * 创建分类。
     *
     * @param request 分类请求
     * @return 分类 ID
     */
    @Override
    public Long createCategory(CategoryRequest request) {
        permissionService.requirePermission("category:create");
        validateCategoryRequest(request, null);
        BusCategory category = buildCategory(null, request);
        categoryMapper.insert(category);
        return category.getId();
    }

    /**
     * 修改分类。
     *
     * @param categoryId 分类 ID
     * @param request 分类请求
     */
    @Override
    public void updateCategory(Long categoryId, CategoryRequest request) {
        permissionService.requirePermission("category:update");
        requireId(categoryId, "分类 ID 不能为空");
        if (categoryMapper.selectById(categoryId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
        validateCategoryRequest(request, categoryId);
        categoryMapper.update(buildCategory(categoryId, request));
    }

    /**
     * 删除分类。
     *
     * @param categoryId 分类 ID
     */
    @Override
    public void deleteCategory(Long categoryId) {
        permissionService.requirePermission("category:delete");
        requireId(categoryId, "分类 ID 不能为空");
        if (articleMapper.countByCategoryId(categoryId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该分类下已有稿件，无法删除");
        }
        if (categoryMapper.deleteById(categoryId) == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "分类不存在");
        }
    }

    private BusCategory buildCategory(Long categoryId, CategoryRequest request) {
        BusCategory category = new BusCategory();
        category.setId(categoryId);
        category.setCategoryCode(resolveCategoryCode(request));
        category.setCategoryName(request.getCategoryName().trim());
        category.setDescription(normalizeText(request.getDescription()));
        category.setWritingTip(normalizeText(request.getWritingTip()));
        category.setSortNo(request.getSortNo() == null ? 0 : request.getSortNo());
        category.setStatus(request.getStatus() == null ? DEFAULT_STATUS : request.getStatus());
        return category;
    }

    private void validateCategoryRequest(CategoryRequest request, Long excludeId) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类参数不能为空");
        }
        if (!StringUtils.hasText(request.getCategoryName())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "分类名称不能为空");
        }
        Integer status = request.getStatus() == null ? DEFAULT_STATUS : request.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "状态值只能为 0 或 1");
        }
        if (categoryMapper.countByName(request.getCategoryName().trim(), excludeId) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "分类名称已存在");
        }
    }

    private String resolveCategoryCode(CategoryRequest request) {
        return request.getCategoryName().trim();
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
}
