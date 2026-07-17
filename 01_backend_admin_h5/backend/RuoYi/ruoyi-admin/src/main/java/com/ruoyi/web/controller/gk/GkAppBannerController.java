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
@RequestMapping("/gk/appBanner")
public class GkAppBannerController extends BaseController
{
    private static final String PREFIX = "gk/appBanner";

    @Autowired
    private GkAppContentService appContentService;

    @RequiresPermissions("gk:appContent:view")
    @GetMapping()
    public String appBanner()
    {
        appContentService.ensureSchema();
        return PREFIX + "/appBanner";
    }

    @RequiresPermissions("gk:appContent:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(@RequestParam Map<String, Object> query)
    {
        startPage();
        return getDataTable(appContentService.listAppBanners(query));
    }

    @RequiresPermissions("gk:appContent:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        appContentService.ensureSchema();
        mmap.put("games", appContentService.listPublishedContentOptions());
        return PREFIX + "/add";
    }

    @RequiresPermissions("gk:appContent:add")
    @Log(title = "APP Banner", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveAppBanner(form, getLoginName()));
    }

    @RequiresPermissions("gk:appContent:edit")
    @GetMapping("/edit/{bannerId}")
    public String edit(@PathVariable("bannerId") Long bannerId, ModelMap mmap)
    {
        appContentService.ensureSchema();
        Map<String, Object> banner = appContentService.getAppBanner(bannerId);
        if (banner == null)
        {
            banner = appContentService.emptyAppBanner(bannerId);
        }
        mmap.put("banner", banner);
        mmap.put("games", appContentService.listPublishedContentOptions());
        return PREFIX + "/edit";
    }

    @RequiresPermissions("gk:appContent:edit")
    @Log(title = "APP Banner", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveAppBanner(form, getLoginName()));
    }

    @RequiresPermissions("gk:appContent:remove")
    @Log(title = "APP Banner", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(appContentService.deleteAppBanners(ids));
    }
}
