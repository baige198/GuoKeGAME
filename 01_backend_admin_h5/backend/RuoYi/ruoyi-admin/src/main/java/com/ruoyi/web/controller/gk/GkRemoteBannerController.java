package com.ruoyi.web.controller.gk;

import java.util.List;
import org.apache.shiro.authz.annotation.Logical;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkRemoteBanner;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkRemoteBannerService;

@Controller
@RequestMapping("/gk/remoteBanner")
public class GkRemoteBannerController extends BaseController
{
    private final String prefix = "gk/remoteBanner";

    @Autowired
    private IGkRemoteBannerService remoteBannerService;

    @Autowired
    private IGkGameService gameService;

    @RequiresPermissions(value = {"gk:remoteBanner:view", "gk:appContent:view"}, logical = Logical.OR)
    @GetMapping()
    public String remoteBanner()
    {
        return prefix + "/remoteBanner";
    }

    @RequiresPermissions(value = {"gk:remoteBanner:list", "gk:appContent:list"}, logical = Logical.OR)
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkRemoteBanner banner)
    {
        startPage();
        List<GkRemoteBanner> list = remoteBannerService.selectRemoteBannerList(banner);
        return getDataTable(list);
    }

    @RequiresPermissions(value = {"gk:remoteBanner:add", "gk:appContent:add"}, logical = Logical.OR)
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        mmap.put("games", gameService.selectGameList(new GkGame()));
        return prefix + "/add";
    }

    @RequiresPermissions(value = {"gk:remoteBanner:add", "gk:appContent:add"}, logical = Logical.OR)
    @Log(title = "Remote Banner", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkRemoteBanner banner)
    {
        normalizeBanner(banner);
        banner.setCreateBy(getLoginName());
        banner.setUpdateBy(getLoginName());
        return toAjax(remoteBannerService.insertRemoteBanner(banner));
    }

    @RequiresPermissions(value = {"gk:remoteBanner:edit", "gk:appContent:edit"}, logical = Logical.OR)
    @GetMapping("/edit/{bannerId}")
    public String edit(@PathVariable("bannerId") Long bannerId, ModelMap mmap)
    {
        mmap.put("banner", remoteBannerService.selectRemoteBannerById(bannerId));
        mmap.put("games", gameService.selectGameList(new GkGame()));
        return prefix + "/edit";
    }

    @RequiresPermissions(value = {"gk:remoteBanner:edit", "gk:appContent:edit"}, logical = Logical.OR)
    @Log(title = "Remote Banner", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkRemoteBanner banner)
    {
        normalizeBanner(banner);
        banner.setUpdateBy(getLoginName());
        return toAjax(remoteBannerService.updateRemoteBanner(banner));
    }

    @RequiresPermissions(value = {"gk:remoteBanner:remove", "gk:appContent:remove"}, logical = Logical.OR)
    @Log(title = "Remote Banner", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(remoteBannerService.deleteRemoteBannerByIds(ids));
    }

    private void normalizeBanner(GkRemoteBanner banner)
    {
        if (StringUtils.isBlank(banner.getImageSourceType()))
        {
            banner.setImageSourceType("remote");
        }
        if (StringUtils.isBlank(banner.getButtonText()))
        {
            banner.setButtonText("查看详情");
        }
        if (StringUtils.isBlank(banner.getThemeName()))
        {
            banner.setThemeName("primary");
        }
        if (StringUtils.isBlank(banner.getSourceType()))
        {
            banner.setSourceType("custom");
        }
        if (StringUtils.isBlank(banner.getTargetUrl()))
        {
            banner.setTargetUrl("");
        }
        if (StringUtils.isBlank(banner.getStatus()))
        {
            banner.setStatus("0");
        }
        if (banner.getSortOrder() == null)
        {
            banner.setSortOrder(0);
        }
    }
}
