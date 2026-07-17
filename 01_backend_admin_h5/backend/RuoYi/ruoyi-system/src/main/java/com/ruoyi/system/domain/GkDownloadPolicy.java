package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GkDownloadPolicy extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long policyId;
    private String policyName;
    private String policyType;
    private String providerScope;
    private String priorityStrategy;
    private String fallbackEnabled;
    private String loginRequired;
    private String status;
    private String description;

    public Long getPolicyId() { return policyId; }
    public void setPolicyId(Long policyId) { this.policyId = policyId; }
    public String getPolicyName() { return policyName; }
    public void setPolicyName(String policyName) { this.policyName = policyName; }
    public String getPolicyType() { return policyType; }
    public void setPolicyType(String policyType) { this.policyType = policyType; }
    public String getProviderScope() { return providerScope; }
    public void setProviderScope(String providerScope) { this.providerScope = providerScope; }
    public String getPriorityStrategy() { return priorityStrategy; }
    public void setPriorityStrategy(String priorityStrategy) { this.priorityStrategy = priorityStrategy; }
    public String getFallbackEnabled() { return fallbackEnabled; }
    public void setFallbackEnabled(String fallbackEnabled) { this.fallbackEnabled = fallbackEnabled; }
    public String getLoginRequired() { return loginRequired; }
    public void setLoginRequired(String loginRequired) { this.loginRequired = loginRequired; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
