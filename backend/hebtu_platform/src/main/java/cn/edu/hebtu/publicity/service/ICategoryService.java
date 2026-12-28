package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.CategoryRequest;
import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import java.util.List;

/**
 * 分类管理服务。
 */
public interface ICategoryService {

    /**
     * 查询全部分类。
     *
     * @return 分类列表
     */
    List<CategoryVO> listCategories();

    /**
     * 查询启用分类选项。
     *
     * @return 分类列表
     */
    List<CategoryVO> listCategoryOptions();

    /**
     * 创建分类。
     *
     * @param request 分类请求
     * @return 分类 ID
     */
    Long createCategory(CategoryRequest request);

    /**
     * 修改分类。
     *
     * @param categoryId 分类 ID
     * @param request 分类请求
     */
    void updateCategory(Long categoryId, CategoryRequest request);

    /**
     * 删除分类。
     *
     * @param categoryId 分类 ID
     */
    void deleteCategory(Long categoryId);
}
