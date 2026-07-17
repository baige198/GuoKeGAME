package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkBatchScrapeItem;
import com.ruoyi.system.domain.GkBatchScrapeJob;
import com.ruoyi.system.domain.GkBatchScrapePreview;

public interface IGkBatchScrapeService
{
    GkBatchScrapePreview previewBatchPage(Long sourceSiteId, String listPageUrl, Integer requestedPageNo);
    Long createBatchJob(Long sourceSiteId, String listPageUrl, Integer requestedPageNo, String operator);
    List<Long> createBatchJobs(Long sourceSiteId, String listPageUrl, Integer startPageNo, Integer endPageNo, String operator);
    List<Long> createMultiSiteBatchJobs(List<Long> sourceSiteIds, Integer startPageNo, Integer endPageNo, String operator);
    void startBatchJob(Long jobId, String operator);
    void deleteBatchJob(Long jobId, String operator);
    GkBatchScrapeJob selectBatchJobById(Long jobId);
    List<GkBatchScrapeJob> selectRecentBatchJobs(int limit);
    List<GkBatchScrapeItem> selectBatchItemsByJobId(Long jobId);
}
