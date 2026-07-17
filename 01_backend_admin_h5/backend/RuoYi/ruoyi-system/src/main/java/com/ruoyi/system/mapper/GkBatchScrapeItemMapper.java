package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.GkBatchScrapeItem;

public interface GkBatchScrapeItemMapper
{
    int insertBatchScrapeItem(GkBatchScrapeItem item);
    int batchInsertBatchScrapeItem(List<GkBatchScrapeItem> items);
    List<GkBatchScrapeItem> selectBatchScrapeItemsByJobId(Long jobId);
    int updateBatchScrapeItem(GkBatchScrapeItem item);
    int updateBatchScrapeItemStatus(@Param("itemId") Long itemId, @Param("itemStatus") String itemStatus,
        @Param("createdGameId") Long createdGameId, @Param("errorMessage") String errorMessage,
        @Param("updateBy") String updateBy);
    int updateBatchScrapeItemStatusIfRunning(@Param("itemId") Long itemId, @Param("itemStatus") String itemStatus,
        @Param("createdGameId") Long createdGameId, @Param("errorMessage") String errorMessage,
        @Param("updateBy") String updateBy);
    int claimBatchScrapeItem(@Param("itemId") Long itemId, @Param("updateBy") String updateBy);
    int cancelActiveItemsByJobId(@Param("jobId") Long jobId, @Param("updateBy") String updateBy,
        @Param("errorMessage") String errorMessage);
}
