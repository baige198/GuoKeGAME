package com.ruoyi.web.controller.gk;

import java.util.Map;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.service.app.GkAppContentService;

@Controller
@RequestMapping("/gk/appCategory")
public class GkAppCategoryController extends BaseController
{
    private static final String PREFIX = "gk/appCategory";

    @Autowired
    private GkAppContentService appContentService;

    @RequiresPermissions("gk:appCategory:view")
    @GetMapping()
    public String appCategory()
    {
        appContentService.ensureSchema();
        return PREFIX + "/appCategory";
    }

    @RequiresPermissions("gk:appCategory:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(@RequestParam Map<String, Object> query)
    {
        startPage();
        return getDataTable(appContentService.listCategories(query));
    }

    @RequiresPermissions("gk:appCategory:add")
    @GetMapping("/add")
    public String add()
    {
        return PREFIX + "/add";
    }

    @RequiresPermissions("gk:appCategory:add")
    @Log(title = "APP Category", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveCategory(form, getLoginName()));
    }

    @RequiresPermissions("gk:appCategory:edit")
    @GetMapping("/edit/{categoryId}")
    public String edit(@PathVariable("categoryId") Long categoryId, ModelMap mmap)
    {
        mmap.put("category", appContentService.getCategory(categoryId));
        return PREFIX + "/edit";
    }

    @RequiresPermissions("gk:appCategory:edit")
    @Log(title = "APP Category", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveCategory(form, getLoginName()));
    }

    @RequiresPermissions("gk:appCategory:remove")
    @Log(title = "APP Category", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(appContentService.deleteCategories(ids));
    }
}
