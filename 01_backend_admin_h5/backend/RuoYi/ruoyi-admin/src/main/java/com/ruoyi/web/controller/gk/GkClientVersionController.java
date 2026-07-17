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
import com.ruoyi.system.domain.GkClientVersion;
import com.ruoyi.system.service.IGkClientVersionService;

@Controller
@RequestMapping("/gk/clientVersion")
public class GkClientVersionController extends BaseController
{
    private final String prefix = "gk/clientVersion";

    @Autowired
    private IGkClientVersionService clientVersionService;

    @RequiresPermissions("gk:clientVersion:view")
    @GetMapping()
    public String clientVersion()
    {
        return prefix + "/clientVersion";
    }

    @RequiresPermissions("gk:clientVersion:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkClientVersion clientVersion)
    {
        startPage();
        List<GkClientVersion> list = clientVersionService.selectClientVersionList(clientVersion);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:clientVersion:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("gk:clientVersion:add")
    @Log(title = "客户端版本", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkClientVersion clientVersion)
    {
        clientVersion.setCreateBy(getLoginName());
        clientVersion.setUpdateBy(getLoginName());
        return toAjax(clientVersionService.insertClientVersion(clientVersion));
    }

    @RequiresPermissions("gk:clientVersion:edit")
    @GetMapping("/edit/{clientVersionId}")
    public String edit(@PathVariable("clientVersionId") Long clientVersionId, ModelMap mmap)
    {
        mmap.put("clientVersion", clientVersionService.selectClientVersionById(clientVersionId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:clientVersion:edit")
    @Log(title = "客户端版本", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkClientVersion clientVersion)
    {
        clientVersion.setUpdateBy(getLoginName());
        return toAjax(clientVersionService.updateClientVersion(clientVersion));
    }

    @RequiresPermissions("gk:clientVersion:remove")
    @Log(title = "客户端版本", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(clientVersionService.deleteClientVersionByIds(ids));
    }
}
