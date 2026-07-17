package com.ruoyi.web.controller.gk;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.ui.ModelMap;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.GkCategory;
import com.ruoyi.system.service.IGkCategoryService;

@Controller
@RequestMapping("/gk/category")
public class GkCategoryController extends BaseController
{
    private final String prefix = "gk/category";

    @Autowired
    private IGkCategoryService categoryService;

    @RequiresPermissions("gk:category:view")
    @GetMapping()
    public String category()
    {
        return prefix + "/category";
    }

    @RequiresPermissions("gk:category:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkCategory category)
    {
        startPage();
        List<GkCategory> list = categoryService.selectCategoryList(category);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:category:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("gk:category:add")
    @Log(title = "游戏分类", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkCategory category)
    {
        category.setCreateBy(getLoginName());
        category.setUpdateBy(getLoginName());
        return toAjax(categoryService.insertCategory(category));
    }

    @RequiresPermissions("gk:category:edit")
    @GetMapping("/edit/{categoryId}")
    public String edit(@PathVariable("categoryId") Long categoryId, ModelMap mmap)
    {
        mmap.put("category", categoryService.selectCategoryById(categoryId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:category:edit")
    @Log(title = "游戏分类", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkCategory category)
    {
        category.setUpdateBy(getLoginName());
        return toAjax(categoryService.updateCategory(category));
    }

    @RequiresPermissions("gk:category:remove")
    @Log(title = "游戏分类", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(categoryService.deleteCategoryByIds(ids));
    }
}
