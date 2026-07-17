package com.ruoyi.web.controller.gk;

import java.util.Map;
import org.apache.commons.lang3.StringUtils;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/gk/appScrape")
public class GkAppScrapeController extends BaseController
{
    private static final String PREFIX = "gk/appScrape";

    @Autowired
    private GkAppContentService appContentService;

    @RequiresPermissions("gk:appScrape:view")
    @GetMapping()
    public String appScrape()
    {
        appContentService.ensureSchema();
        return PREFIX + "/appScrape";
    }

    @RequiresPermissions("gk:appScrape:view")
    @GetMapping("/tasks")
    public String tasks()
    {
        appContentService.ensureSchema();
        return PREFIX + "/tasks";
    }

    @RequiresPermissions("gk:appScrape:view")
    @PostMapping("/tasks/list")
    @ResponseBody
    public TableDataInfo taskList(@RequestParam Map<String, Object> query)
    {
        startPage();
        return getDataTable(appContentService.listScrapeTasks(query));
    }

    @RequiresPermissions("gk:appScrape:view")
    @PostMapping("/tasks/items")
    @ResponseBody
    public AjaxResult taskItems(Long taskId)
    {
        return AjaxResult.success(appContentService.listScrapeTaskItems(taskId));
    }

    @RequiresPermissions("gk:appScrape:view")
    @PostMapping("/ghxiAuth")
    @ResponseBody
    public AjaxResult ghxiAuth()
    {
        return AjaxResult.success(appContentService.getGhxiAuthConfig());
    }

    @RequiresPermissions("gk:appScrape:import")
    @Log(title = "GHXi Auth Config", businessType = BusinessType.UPDATE)
    @PostMapping("/ghxiAuth/save")
    @ResponseBody
    public AjaxResult saveGhxiAuth(@RequestParam Map<String, Object> form)
    {
        return toAjax(appContentService.saveGhxiAuthConfig(form, getLoginName()));
    }

    @RequiresPermissions("gk:appScrape:preview")
    @PostMapping("/preview")
    @ResponseBody
    public AjaxResult preview(String sourceKey, String listPageUrl, Integer requestedPageNo, Integer startPageNo, Integer endPageNo)
    {
        if (StringUtils.isBlank(listPageUrl))
        {
            return AjaxResult.error("Please enter a source list URL.");
        }
        Integer start = startPageNo == null ? requestedPageNo : startPageNo;
        Integer end = endPageNo == null ? start : endPageNo;
        try
        {
            return AjaxResult.success(appContentService.previewSourceRange(sourceKey, listPageUrl, start, end));
        }
        catch (IllegalArgumentException ex)
        {
            return AjaxResult.error(ex.getMessage());
        }
    }

    @RequiresPermissions("gk:appScrape:import")
    @Log(title = "APP Scrape Import", businessType = BusinessType.INSERT)
    @PostMapping("/import")
    @ResponseBody
    public AjaxResult importItems(String sourceKey, String listPageUrl, Integer requestedPageNo, Integer startPageNo, Integer endPageNo)
    {
        if (StringUtils.isBlank(listPageUrl))
        {
            return AjaxResult.error("Please enter a source list URL.");
        }
        Integer start = startPageNo == null ? requestedPageNo : startPageNo;
        Integer end = endPageNo == null ? start : endPageNo;
        try
        {
            return AjaxResult.success(appContentService.importSourceRange(sourceKey, listPageUrl, start, end, getLoginName()));
        }
        catch (IllegalArgumentException ex)
        {
            return AjaxResult.error(ex.getMessage());
        }
    }

    @RequiresPermissions("gk:appScrape:import")
    @Log(title = "APP Download Validate", businessType = BusinessType.UPDATE)
    @PostMapping("/validateDownloads")
    @ResponseBody
    public AjaxResult validateDownloads(String sourceKey)
    {
        int invalid = appContentService.validateExistingDownloadUrls(sourceKey);
        AjaxResult result = AjaxResult.success("Download validation finished.");
        result.put("invalid", invalid);
        return result;
    }
}
