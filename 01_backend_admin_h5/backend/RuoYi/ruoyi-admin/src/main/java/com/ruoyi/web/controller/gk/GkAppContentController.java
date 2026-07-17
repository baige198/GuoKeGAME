package com.ruoyi.web.controller.gk;

import java.util.HashMap;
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
@RequestMapping("/gk/appContent")
public class GkAppContentController extends BaseController
{
    private static final String PREFIX = "gk/appContent";

    @Autowired
    private GkAppContentService appContentService;

    @RequiresPermissions("gk:appContent:view")
    @GetMapping()
    public String appContent(ModelMap mmap)
    {
        appContentService.ensureSchema();
        mmap.put("categories", appContentService.listCategories(new HashMap<String, Object>()));
        return PREFIX + "/appContent";
    }

    @RequiresPermissions("gk:appContent:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(@RequestParam Map<String, Object> query)
    {
        startPage();
        return getDataTable(appContentService.listContents(query));
    }

    @RequiresPermissions("gk:appContent:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        mmap.put("categories", appContentService.listCategories(new HashMap<String, Object>()));
        return PREFIX + "/add";
    }

    @RequiresPermissions("gk:appContent:add")
    @Log(title = "APP Content", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveContent(form, getLoginName()));
    }

    @RequiresPermissions("gk:appContent:edit")
    @GetMapping("/edit/{contentId}")
    public String edit(@PathVariable("contentId") Long contentId, ModelMap mmap)
    {
        mmap.put("content", appContentService.getContent(contentId));
        mmap.put("categories", appContentService.listCategories(new HashMap<String, Object>()));
        return PREFIX + "/edit";
    }

    @RequiresPermissions("gk:appContent:edit")
    @Log(title = "APP Content", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveContent(form, getLoginName()));
    }

    @RequiresPermissions("gk:appContent:remove")
    @Log(title = "APP Content", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(appContentService.deleteContents(ids));
    }
}
