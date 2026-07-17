package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkDownloadPolicy;

public interface IGkDownloadPolicyService
{
    GkDownloadPolicy selectPolicyById(Long policyId);
    List<GkDownloadPolicy> selectPolicyList(GkDownloadPolicy policy);
    int insertPolicy(GkDownloadPolicy policy);
    int updatePolicy(GkDownloadPolicy policy);
    int deletePolicyByIds(String ids);
}
