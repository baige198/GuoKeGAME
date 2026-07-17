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
import com.ruoyi.system.domain.GkRemoteNotice;
import com.ruoyi.system.service.IGkRemoteNoticeService;

@Controller
@RequestMapping("/gk/remoteNotice")
public class GkRemoteNoticeController extends BaseController
{
    private final String prefix = "gk/remoteNotice";

    @Autowired
    private IGkRemoteNoticeService remoteNoticeService;

    @RequiresPermissions("gk:remoteNotice:view")
    @GetMapping()
    public String remoteNotice()
    {
        return prefix + "/remoteNotice";
    }

    @RequiresPermissions("gk:remoteNotice:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkRemoteNotice notice)
    {
        startPage();
        List<GkRemoteNotice> list = remoteNoticeService.selectRemoteNoticeList(notice);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:remoteNotice:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("gk:remoteNotice:add")
    @Log(title = "Remote Notice", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkRemoteNotice notice)
    {
        normalizeNotice(notice);
        notice.setCreateBy(getLoginName());
        notice.setUpdateBy(getLoginName());
        return toAjax(remoteNoticeService.insertRemoteNotice(notice));
    }

    @RequiresPermissions("gk:remoteNotice:edit")
    @GetMapping("/edit/{remoteNoticeId}")
    public String edit(@PathVariable("remoteNoticeId") Long remoteNoticeId, ModelMap mmap)
    {
        mmap.put("notice", remoteNoticeService.selectRemoteNoticeById(remoteNoticeId));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:remoteNotice:edit")
    @Log(title = "Remote Notice", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkRemoteNotice notice)
    {
        normalizeNotice(notice);
        notice.setUpdateBy(getLoginName());
        return toAjax(remoteNoticeService.updateRemoteNotice(notice));
    }

    @RequiresPermissions("gk:remoteNotice:remove")
    @Log(title = "Remote Notice", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(remoteNoticeService.deleteRemoteNoticeByIds(ids));
    }

    private void normalizeNotice(GkRemoteNotice notice)
    {
        if (StringUtils.isBlank(notice.getButtonText()))
        {
            notice.setButtonText("立即查看");
        }
        if (StringUtils.isBlank(notice.getTargetUrl()))
        {
            notice.setTargetUrl("");
        }
        if (StringUtils.isBlank(notice.getImageSourceType()))
        {
            notice.setImageSourceType("remote");
        }
        if (StringUtils.isBlank(notice.getStatus()))
        {
            notice.setStatus("0");
        }
        if (notice.getSortOrder() == null)
        {
            notice.setSortOrder(0);
        }
    }
}
