package com.ruoyi.web.controller.gk;

import java.util.List;
import org.apache.commons.lang3.StringUtils;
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
import com.ruoyi.system.domain.GkDownloadPolicy;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkGameVersion;
import com.ruoyi.system.service.IGkDownloadPolicyService;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkGameVersionService;

@Controller
@RequestMapping("/gk/gameVersion")
public class GkGameVersionController extends BaseController
{
    private final String prefix = "gk/gameVersion";

    @Autowired
    private IGkGameVersionService gameVersionService;

    @Autowired
    private IGkGameService gameService;

    @Autowired
    private IGkDownloadPolicyService downloadPolicyService;

    @RequiresPermissions("gk:gameVersion:view")
    @GetMapping()
    public String gameVersion(ModelMap mmap)
    {
        mmap.put("games", gameService.selectGameList(new GkGame()));
        return prefix + "/gameVersion";
    }

    @RequiresPermissions("gk:gameVersion:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkGameVersion gameVersion)
    {
        startPage();
        List<GkGameVersion> list = gameVersionService.selectGameVersionList(gameVersion);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:gameVersion:add")
    @GetMapping("/add")
    public String add(ModelMap mmap)
    {
        mmap.put("games", gameService.selectGameList(new GkGame()));
        GkDownloadPolicy policy = new GkDownloadPolicy();
        policy.setStatus("0");
        mmap.put("policies", downloadPolicyService.selectPolicyList(policy));
        return prefix + "/add";
    }

    @RequiresPermissions("gk:gameVersion:add")
    @Log(title = "游戏版本", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkGameVersion gameVersion)
    {
        if (gameVersion.getGameId() == null)
        {
            return AjaxResult.error("请先选择所属游戏");
        }
        if (gameService.selectGameById(gameVersion.getGameId()) == null)
        {
            return AjaxResult.error("所选游戏不存在，请先新增游戏");
        }
        if (StringUtils.isBlank(gameVersion.getVersionName()))
        {
            return AjaxResult.error("请填写版本名称");
        }
        gameVersion.setCreateBy(getLoginName());
        gameVersion.setUpdateBy(getLoginName());
        return toAjax(gameVersionService.insertGameVersion(gameVersion));
    }

    @RequiresPermissions("gk:gameVersion:edit")
    @GetMapping("/edit/{versionId}")
    public String edit(@PathVariable("versionId") Long versionId, ModelMap mmap)
    {
        mmap.put("games", gameService.selectGameList(new GkGame()));
        GkDownloadPolicy policy = new GkDownloadPolicy();
        policy.setStatus("0");
        mmap.put("policies", downloadPolicyService.selectPolicyList(policy));
        mmap.put("gameVersion", gameVersionService.selectGameVersionById(versionId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:gameVersion:edit")
    @Log(title = "游戏版本", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkGameVersion gameVersion)
    {
        gameVersion.setUpdateBy(getLoginName());
        return toAjax(gameVersionService.updateGameVersion(gameVersion));
    }

    @RequiresPermissions("gk:gameVersion:remove")
    @Log(title = "游戏版本", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(gameVersionService.deleteGameVersionByIds(ids));
    }
}
