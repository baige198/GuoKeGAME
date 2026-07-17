package com.ruoyi.web.controller.gk;

import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.ruoyi.system.service.IGkDashboardService;

@Controller
@RequestMapping("/gk/dashboard")
public class GkDashboardController
{
    private static final SimpleDateFormat DASHBOARD_CLOCK = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    @Autowired
    private IGkDashboardService dashboardService;

    @RequiresPermissions("gk:dashboard:view")
    @GetMapping()
    public String dashboard(@RequestParam(value = "mode", required = false, defaultValue = "30d") String mode, ModelMap mmap)
    {
        mmap.put("stats", dashboardService.selectStats(mode));
        mmap.put("nowText", DASHBOARD_CLOCK.format(new Date()));
        mmap.put("trendMode", normalizeMode(mode));
        mmap.put("trendRealtimeUrl", "/gk/dashboard?mode=realtime");
        mmap.put("trendThirtyDayUrl", "/gk/dashboard?mode=30d");
        mmap.put("trendRetentionUrl", "/gk/dashboard?mode=retention");
        return "gk/dashboard/dashboard";
    }

    private String normalizeMode(String mode)
    {
        if ("realtime".equalsIgnoreCase(mode))
        {
            return "realtime";
        }
        if ("retention".equalsIgnoreCase(mode))
        {
            return "retention";
        }
        return "30d";
    }
}
