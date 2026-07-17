package com.ruoyi.system.service;

import com.ruoyi.system.domain.GkScrapePayload;

public interface IGkSingleScrapeService
{
    GkScrapePayload scrapeDetail(Long sourceSiteId, String detailUrl);
}
