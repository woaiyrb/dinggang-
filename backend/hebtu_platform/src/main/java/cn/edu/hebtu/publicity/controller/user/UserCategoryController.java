package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ICategoryService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户端分类选择接口。
 */
@RestController
@RequestMapping("/user/categories")
@RequiredArgsConstructor
public class UserCategoryController {

    private final ICategoryService categoryService;

    @GetMapping
    public Result<List<CategoryVO>> listCategories() {
        return Result.success(categoryService.listCategoryOptions());
    }
}
