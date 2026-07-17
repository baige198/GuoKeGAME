package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.GkCategory;

public interface GkCategoryMapper
{
    GkCategory selectCategoryById(Long categoryId);
    GkCategory selectCategoryByExactName(@Param("categoryName") String categoryName);
    GkCategory selectCategoryBySlug(@Param("slug") String slug);
    List<GkCategory> selectCategoryList(GkCategory category);
    int insertCategory(GkCategory category);
    int updateCategory(GkCategory category);
    int deleteCategoryByIds(String[] categoryIds);
}
