package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.GkBatchScrapeJob;

public interface GkBatchScrapeJobMapper
{
    int insertBatchScrapeJob(GkBatchScrapeJob job);
    GkBatchScrapeJob selectBatchScrapeJobById(Long jobId);
    List<GkBatchScrapeJob> selectRecentBatchScrapeJobs(@Param("limit") int limit);
    int updateBatchScrapeJob(GkBatchScrapeJob job);
    int resetRunningJobsToPending(@Param("updateBy") String updateBy, @Param("remark") String remark);
    int updateJobStatus(@Param("jobId") Long jobId, @Param("jobStatus") String jobStatus,
        @Param("updateBy") String updateBy, @Param("remark") String remark);
    int claimBatchJobForStart(@Param("jobId") Long jobId, @Param("updateBy") String updateBy,
        @Param("remark") String remark);
    int updateJobProgressIfRunning(@Param("jobId") Long jobId, @Param("successCount") Integer successCount,
        @Param("failedCount") Integer failedCount, @Param("skippedCount") Integer skippedCount,
        @Param("updateBy") String updateBy, @Param("remark") String remark);
    int completeBatchJobIfRunning(@Param("jobId") Long jobId, @Param("successCount") Integer successCount,
        @Param("failedCount") Integer failedCount, @Param("skippedCount") Integer skippedCount,
        @Param("updateBy") String updateBy, @Param("remark") String remark);
    int failBatchJobIfActive(@Param("jobId") Long jobId, @Param("updateBy") String updateBy,
        @Param("remark") String remark);
}
