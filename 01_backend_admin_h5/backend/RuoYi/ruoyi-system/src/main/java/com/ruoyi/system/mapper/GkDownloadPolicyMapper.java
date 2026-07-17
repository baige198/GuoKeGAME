package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkDownloadPolicy;

public interface GkDownloadPolicyMapper
{
    GkDownloadPolicy selectPolicyById(Long policyId);
    List<GkDownloadPolicy> selectPolicyList(GkDownloadPolicy policy);
    int insertPolicy(GkDownloadPolicy policy);
    int updatePolicy(GkDownloadPolicy policy);
    int deletePolicyByIds(String[] policyIds);
}
