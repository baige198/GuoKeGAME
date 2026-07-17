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
import com.ruoyi.system.domain.GkFriendLink;
import com.ruoyi.system.service.IGkFriendLinkService;

@Controller
@RequestMapping("/gk/friendLink")
public class GkFriendLinkController extends BaseController
{
    private final String prefix = "gk/friendLink";

    @Autowired
    private IGkFriendLinkService friendLinkService;

    @RequiresPermissions(value = {"gk:friendLink:view", "gk:appContent:view"}, logical = Logical.OR)
    @GetMapping()
    public String friendLink()
    {
        return prefix + "/friendLink";
    }

    @RequiresPermissions(value = {"gk:friendLink:list", "gk:appContent:list"}, logical = Logical.OR)
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkFriendLink friendLink)
    {
        startPage();
        List<GkFriendLink> list = friendLinkService.selectFriendLinkList(friendLink);
        return getDataTable(list);
    }

    @RequiresPermissions(value = {"gk:friendLink:add", "gk:appContent:add"}, logical = Logical.OR)
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions(value = {"gk:friendLink:add", "gk:appContent:add"}, logical = Logical.OR)
    @Log(title = "友情链接", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkFriendLink friendLink)
    {
        friendLink.setCreateBy(getLoginName());
        friendLink.setUpdateBy(getLoginName());
        return toAjax(friendLinkService.insertFriendLink(friendLink));
    }

    @RequiresPermissions(value = {"gk:friendLink:edit", "gk:appContent:edit"}, logical = Logical.OR)
    @GetMapping("/edit/{linkId}")
    public String edit(@PathVariable("linkId") Long linkId, ModelMap mmap)
    {
        mmap.put("friendLink", friendLinkService.selectFriendLinkById(linkId));
        return prefix + "/edit";
    }

    @RequiresPermissions(value = {"gk:friendLink:edit", "gk:appContent:edit"}, logical = Logical.OR)
    @Log(title = "友情链接", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkFriendLink friendLink)
    {
        friendLink.setUpdateBy(getLoginName());
        return toAjax(friendLinkService.updateFriendLink(friendLink));
    }

    @RequiresPermissions(value = {"gk:friendLink:remove", "gk:appContent:remove"}, logical = Logical.OR)
    @Log(title = "友情链接", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(friendLinkService.deleteFriendLinkByIds(ids));
    }
}
