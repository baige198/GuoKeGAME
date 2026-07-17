package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkCategory;
import com.ruoyi.system.mapper.GkCategoryMapper;
import com.ruoyi.system.service.IGkCategoryService;

@Service
public class GkCategoryServiceImpl implements IGkCategoryService
{
    @Autowired
    private GkCategoryMapper categoryMapper;

    @Override
    public GkCategory selectCategoryById(Long categoryId) { return categoryMapper.selectCategoryById(categoryId); }

    @Override
    public List<GkCategory> selectCategoryList(GkCategory category) { return categoryMapper.selectCategoryList(category); }

    @Override
    public int insertCategory(GkCategory category) { return categoryMapper.insertCategory(category); }

    @Override
    public int updateCategory(GkCategory category) { return categoryMapper.updateCategory(category); }

    @Override
    public int deleteCategoryByIds(String ids) { return categoryMapper.deleteCategoryByIds(Convert.toStrArray(ids)); }
}
