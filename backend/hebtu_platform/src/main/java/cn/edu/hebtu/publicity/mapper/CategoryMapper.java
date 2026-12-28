package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.pojo.BusCategory;
import cn.edu.hebtu.publicity.entity.vo.CategoryVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 分类数据访问。
 */
@Mapper
public interface CategoryMapper {

    @Select("""
        SELECT id, category_name AS categoryName, description,
               writing_tips AS writingTip, sort_order AS sortNo, status
        FROM bus_category
        ORDER BY sort_order ASC, id ASC
        """)
    List<CategoryVO> selectAll();

    @Select("""
        SELECT id, category_name AS categoryName, description,
               writing_tips AS writingTip, sort_order AS sortNo, status
        FROM bus_category
        WHERE status = 1
        ORDER BY sort_order ASC, id ASC
        """)
    List<CategoryVO> selectActiveOptions();

    @Select("""
        SELECT id, category_code, category_name, description,
               writing_tips AS writingTip, example_url, sort_order AS sortNo, status
        FROM bus_category
        WHERE id = #{id}
        LIMIT 1
        """)
    BusCategory selectById(@Param("id") Long id);

    @Select("""
        SELECT COUNT(1)
        FROM bus_category
        WHERE category_name = #{categoryName}
          AND (#{excludeId} IS NULL OR id <> #{excludeId})
        """)
    int countByName(@Param("categoryName") String categoryName, @Param("excludeId") Long excludeId);

    @Insert("""
        INSERT INTO bus_category (
            category_code, category_name, description, writing_tips,
            sort_order, status
        ) VALUES (
            #{category.categoryCode}, #{category.categoryName}, #{category.description},
            #{category.writingTip}, #{category.sortNo}, #{category.status}
        )
        """)
    @Options(useGeneratedKeys = true, keyProperty = "category.id")
    int insert(@Param("category") BusCategory category);

    @Update("""
        UPDATE bus_category
        SET category_name = #{category.categoryName},
            description = #{category.description},
            writing_tips = #{category.writingTip},
            sort_order = #{category.sortNo},
            status = #{category.status}
        WHERE id = #{category.id}
        """)
    int update(@Param("category") BusCategory category);

    @Update("""
        UPDATE bus_category
        SET status = 0
        WHERE id = #{id}
        """)
    int disable(@Param("id") Long id);

    @org.apache.ibatis.annotations.Delete("""
        DELETE FROM bus_category
        WHERE id = #{id}
        """)
    int deleteById(@Param("id") Long id);
}
