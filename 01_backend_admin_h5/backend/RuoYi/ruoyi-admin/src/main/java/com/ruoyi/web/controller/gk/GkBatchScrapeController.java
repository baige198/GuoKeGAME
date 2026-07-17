package com.ruoyi.web.controller.gk;

import java.util.ArrayList;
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
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.GkBatchScrapeItem;
import com.ruoyi.system.domain.GkBatchScrapeJob;
import com.ruoyi.system.domain.GkBatchScrapePreview;
import com.ruoyi.system.domain.GkSourceSite;
import com.ruoyi.system.service.IGkBatchScrapeService;
import com.ruoyi.system.service.IGkSourceSiteService;

@Controller
@RequestMapping("/gk/batchScrape")
public class GkBatchScrapeController extends BaseController
{
    private static final String PREFIX = "gk/batchScrape";

    @Autowired
    private IGkSourceSiteService sourceSiteService;

    @Autowired
    private IGkBatchScrapeService batchScrapeService;

    @RequiresPermissions("gk:batchScrape:view")
    @GetMapping()
    public String batchScrape(ModelMap mmap)
    {
        GkSourceSite sourceSite = new GkSourceSite();
        sourceSite.setStatus("0");
        mmap.put("sourceSites", sourceSiteService.selectSourceSiteList(sourceSite));
        return PREFIX + "/batchScrape";
    }

    @RequiresPermissions("gk:batchScrape:preview")
    @PostMapping("/preview")
    @ResponseBody
    public AjaxResult preview(Long sourceSiteId, String listPageUrl, Integer requestedPageNo)
    {
        if (sourceSiteId == null)
        {
            return AjaxResult.error("Please select a source site.");
        }
        if (StringUtils.isBlank(listPageUrl))
        {
            return AjaxResult.error("Please enter the list page URL.");
        }
        GkBatchScrapePreview preview = batchScrapeService.previewBatchPage(sourceSiteId, listPageUrl, requestedPageNo);
        return AjaxResult.success(preview);
    }

    @RequiresPermissions("gk:batchScrape:add")
    @Log(title = "Batch Scrape Job", businessType = BusinessType.INSERT)
    @PostMapping("/create")
    @ResponseBody
    public AjaxResult create(Long sourceSiteId, String listPageUrl, Integer requestedPageNo)
    {
        if (sourceSiteId == null)
        {
            return AjaxResult.error("Please select a source site.");
        }
        if (StringUtils.isBlank(listPageUrl))
        {
            return AjaxResult.error("Please enter the list page URL.");
        }

        Long jobId = batchScrapeService.createBatchJob(sourceSiteId, listPageUrl, requestedPageNo, getLoginName());
        AjaxResult result = AjaxResult.success("Batch scrape job created.");
        result.put("jobId", jobId);
        result.put("job", batchScrapeService.selectBatchJobById(jobId));
        return result;
    }

    @RequiresPermissions("gk:batchScrape:add")
    @Log(title = "Batch Scrape Jobs", businessType = BusinessType.INSERT)
    @PostMapping("/createPages")
    @ResponseBody
    public AjaxResult createPages(Long sourceSiteId, String listPageUrl, Integer startPageNo, Integer endPageNo)
    {
        if (sourceSiteId == null)
        {
            return AjaxResult.error("Please select a source site.");
        }
        if (StringUtils.isBlank(listPageUrl))
        {
            return AjaxResult.error("Please enter the list page URL.");
        }
        List<Long> jobIds = batchScrapeService.createBatchJobs(sourceSiteId, listPageUrl, startPageNo, endPageNo, getLoginName());
        AjaxResult result = AjaxResult.success("Batch scrape jobs created.");
        result.put("jobIds", jobIds);
        result.put("count", jobIds.size());
        return result;
    }

    @RequiresPermissions("gk:batchScrape:add")
    @Log(title = "Multi Site Batch Scrape Jobs", businessType = BusinessType.INSERT)
    @PostMapping("/createMulti")
    @ResponseBody
    public AjaxResult createMulti(String sourceSiteIds, Integer startPageNo, Integer endPageNo)
    {
        List<Long> ids = parseSourceSiteIds(sourceSiteIds);
        if (ids.isEmpty())
        {
            return AjaxResult.error("Please select at least one source site.");
        }
        List<Long> jobIds = batchScrapeService.createMultiSiteBatchJobs(ids, startPageNo, endPageNo, getLoginName());
        AjaxResult result = AjaxResult.success("Multi site batch scrape jobs created.");
        result.put("jobIds", jobIds);
        result.put("count", jobIds.size());
        return result;
    }

    @RequiresPermissions("gk:batchScrape:view")
    @PostMapping("/jobs")
    @ResponseBody
    public AjaxResult jobs(Integer limit)
    {
        List<GkBatchScrapeJob> jobs = batchScrapeService.selectRecentBatchJobs(limit == null ? 20 : limit.intValue());
        return AjaxResult.success(jobs);
    }

    @RequiresPermissions("gk:batchScrape:view")
    @GetMapping("/job/{jobId}")
    @ResponseBody
    public AjaxResult job(@PathVariable("jobId") Long jobId)
    {
        GkBatchScrapeJob job = batchScrapeService.selectBatchJobById(jobId);
        if (job == null)
        {
            return AjaxResult.error("Batch scrape job not found.");
        }
        return AjaxResult.success(job);
    }

    @RequiresPermissions("gk:batchScrape:view")
    @GetMapping("/job/{jobId}/items")
    @ResponseBody
    public AjaxResult items(@PathVariable("jobId") Long jobId)
    {
        return AjaxResult.success(batchScrapeService.selectBatchItemsByJobId(jobId));
    }

    @RequiresPermissions("gk:batchScrape:process")
    @Log(title = "Start Batch Scrape Job", businessType = BusinessType.UPDATE)
    @PostMapping("/start")
    @ResponseBody
    public AjaxResult start(Long jobId)
    {
        if (jobId == null)
        {
            return AjaxResult.error("Missing job id.");
        }
        batchScrapeService.startBatchJob(jobId, getLoginName());
        AjaxResult result = AjaxResult.success("Batch scrape job started.");
        result.put("job", batchScrapeService.selectBatchJobById(jobId));
        return result;
    }

    @RequiresPermissions("gk:batchScrape:process")
    @Log(title = "Delete Batch Scrape Job", businessType = BusinessType.DELETE)
    @PostMapping("/delete")
    @ResponseBody
    public AjaxResult delete(Long jobId)
    {
        if (jobId == null)
        {
            return AjaxResult.error("Missing job id.");
        }
        batchScrapeService.deleteBatchJob(jobId, getLoginName());
        return AjaxResult.success("Batch scrape job deleted.");
    }

    private List<Long> parseSourceSiteIds(String sourceSiteIds)
    {
        List<Long> ids = new ArrayList<Long>();
        if (StringUtils.isBlank(sourceSiteIds))
        {
            return ids;
        }
        for (String part : sourceSiteIds.split(","))
        {
            try
            {
                Long value = Long.valueOf(StringUtils.trimToEmpty(part));
                if (!ids.contains(value))
                {
                    ids.add(value);
                }
            }
            catch (Exception ignored)
            {
            }
        }
        return ids;
    }
}
