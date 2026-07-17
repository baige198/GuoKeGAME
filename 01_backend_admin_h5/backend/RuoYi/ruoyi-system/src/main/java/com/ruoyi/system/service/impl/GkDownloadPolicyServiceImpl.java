package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkDownloadPolicy;
import com.ruoyi.system.mapper.GkDownloadPolicyMapper;
import com.ruoyi.system.service.IGkDownloadPolicyService;

@Service
public class GkDownloadPolicyServiceImpl implements IGkDownloadPolicyService
{
    @Autowired
    private GkDownloadPolicyMapper policyMapper;

    @Override
    public GkDownloadPolicy selectPolicyById(Long policyId) { return policyMapper.selectPolicyById(policyId); }

    @Override
    public List<GkDownloadPolicy> selectPolicyList(GkDownloadPolicy policy) { return policyMapper.selectPolicyList(policy); }

    @Override
    public int insertPolicy(GkDownloadPolicy policy) { return policyMapper.insertPolicy(policy); }

    @Override
    public int updatePolicy(GkDownloadPolicy policy) { return policyMapper.updatePolicy(policy); }

    @Override
    public int deletePolicyByIds(String ids) { return policyMapper.deletePolicyByIds(Convert.toStrArray(ids)); }
}
