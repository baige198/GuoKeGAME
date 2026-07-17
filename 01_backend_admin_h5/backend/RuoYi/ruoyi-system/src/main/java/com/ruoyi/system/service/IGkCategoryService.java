package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkCategory;

public interface IGkCategoryService
{
    GkCategory selectCategoryById(Long categoryId);
    List<GkCategory> selectCategoryList(GkCategory category);
    int insertCategory(GkCategory category);
    int updateCategory(GkCategory category);
    int deleteCategoryByIds(String ids);
}
