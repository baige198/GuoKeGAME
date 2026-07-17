package com.ruoyi.web.controller.gk;

import java.util.List;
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
import com.ruoyi.system.domain.GkRemoteSplash;
import com.ruoyi.system.service.IGkRemoteSplashService;

@Controller
@RequestMapping("/gk/remoteSplash")
public class GkRemoteSplashController extends BaseController
{
    private final String prefix = "gk/remoteSplash";

    @Autowired
    private IGkRemoteSplashService remoteSplashService;

    @RequiresPermissions("gk:remoteSplash:view")
    @GetMapping()
    public String remoteSplash()
    {
        return prefix + "/remoteSplash";
    }

    @RequiresPermissions("gk:remoteSplash:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkRemoteSplash splash)
    {
        startPage();
        List<GkRemoteSplash> list = remoteSplashService.selectRemoteSplashList(splash);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:remoteSplash:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("gk:remoteSplash:add")
    @Log(title = "Remote Splash", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkRemoteSplash splash)
    {
        normalizeSplash(splash);
        splash.setCreateBy(getLoginName());
        splash.setUpdateBy(getLoginName());
        return toAjax(remoteSplashService.insertRemoteSplash(splash));
    }

    @RequiresPermissions("gk:remoteSplash:edit")
    @GetMapping("/edit/{splashId}")
    public String edit(@PathVariable("splashId") Long splashId, ModelMap mmap)
    {
        mmap.put("splash", remoteSplashService.selectRemoteSplashById(splashId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:remoteSplash:edit")
    @Log(title = "Remote Splash", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkRemoteSplash splash)
    {
        normalizeSplash(splash);
        splash.setUpdateBy(getLoginName());
        return toAjax(remoteSplashService.updateRemoteSplash(splash));
    }

    @RequiresPermissions("gk:remoteSplash:remove")
    @Log(title = "Remote Splash", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(remoteSplashService.deleteRemoteSplashByIds(ids));
    }

    private void normalizeSplash(GkRemoteSplash splash)
    {
        if (StringUtils.isBlank(splash.getTargetUrl()))
        {
            splash.setTargetUrl("");
        }
        if (StringUtils.isBlank(splash.getImageSourceType()))
        {
            splash.setImageSourceType("remote");
        }
        if (StringUtils.isBlank(splash.getStatus()))
        {
            splash.setStatus("0");
        }
        if (splash.getSortOrder() == null)
        {
            splash.setSortOrder(0);
        }
    }
}
