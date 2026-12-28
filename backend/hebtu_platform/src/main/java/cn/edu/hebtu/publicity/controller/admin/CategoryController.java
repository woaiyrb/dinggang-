package cn.edu.hebtu.publicity.controller.admin;

import cn.edu.hebtu.publicity.entity.dto.CategoryRequest;
import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ICategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端分类接口。
 */
@RestController
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
@Validated
public class CategoryController {

    private final ICategoryService categoryService;

    @GetMapping
    public Result<List<CategoryVO>> listCategories() {
        return Result.success(categoryService.listCategories());
    }

    @PostMapping
    public Result<IdResponseVO> createCategory(@RequestBody CategoryRequest request) {
        return Result.success(new IdResponseVO(categoryService.createCategory(request)));
    }

    @PatchMapping("/{category_id}")
    public Result<Void> updateCategory(
        @PathVariable("category_id") Long categoryId,
        @RequestBody CategoryRequest request
    ) {
        categoryService.updateCategory(categoryId, request);
        return Result.success();
    }

    @PostMapping("/{category_id}/update")
    public Result<Void> updateCategoryViaPost(
        @PathVariable("category_id") Long categoryId,
        @RequestBody CategoryRequest request
    ) {
        return updateCategory(categoryId, request);
    }

    @DeleteMapping("/{category_id}")
    public Result<Void> deleteCategory(@PathVariable("category_id") Long categoryId) {
        categoryService.deleteCategory(categoryId);
        return Result.success();
    }

    @PostMapping("/{category_id}/delete")
    public Result<Void> deleteCategoryViaPost(@PathVariable("category_id") Long categoryId) {
        return deleteCategory(categoryId);
    }
}
