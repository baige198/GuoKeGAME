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
import com.ruoyi.system.domain.GkUserProfile;
import com.ruoyi.system.service.IGkUserProfileService;

@Controller
@RequestMapping("/gk/userProfile")
public class GkUserProfileController extends BaseController
{
    private final String prefix = "gk/userProfile";

    @Autowired
    private IGkUserProfileService userProfileService;

    @RequiresPermissions("gk:userProfile:view")
    @GetMapping()
    public String userProfile()
    {
        return prefix + "/userProfile";
    }

    @RequiresPermissions("gk:userProfile:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkUserProfile userProfile)
    {
        startPage();
        List<GkUserProfile> list = userProfileService.selectUserProfileList(userProfile);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:userProfile:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("gk:userProfile:add")
    @Log(title = "用户资料", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkUserProfile userProfile)
    {
        if (userProfile.getUserId() == null)
        {
            return AjaxResult.error("请填写前端用户 ID");
        }
        if (StringUtils.isBlank(userProfile.getUsername()))
        {
            return AjaxResult.error("请填写用户名");
        }
        GkUserProfile query = new GkUserProfile();
        query.setUserId(userProfile.getUserId());
        if (!userProfileService.selectUserProfileList(query).isEmpty())
        {
            return AjaxResult.error("该前端用户 ID 已存在");
        }
        userProfile.setCreateBy(getLoginName());
        userProfile.setUpdateBy(getLoginName());
        return toAjax(userProfileService.insertUserProfile(userProfile));
    }

    @RequiresPermissions("gk:userProfile:edit")
    @GetMapping("/edit/{profileId}")
    public String edit(@PathVariable("profileId") Long profileId, ModelMap mmap)
    {
        mmap.put("userProfile", userProfileService.selectUserProfileById(profileId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:userProfile:edit")
    @Log(title = "用户资料", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkUserProfile userProfile)
    {
        userProfile.setUpdateBy(getLoginName());
        return toAjax(userProfileService.updateUserProfile(userProfile));
    }

    @RequiresPermissions("gk:userProfile:remove")
    @Log(title = "用户资料", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(userProfileService.deleteUserProfileByIds(ids));
    }
}
