package com.ruoyi.web.controller.gk;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.GkDownloadPolicy;
import com.ruoyi.system.domain.GkOnlineDownloadResult;
import com.ruoyi.system.service.IGkDownloadPolicyService;
import com.ruoyi.system.service.IGkOnlineDownloadService;

@Controller
@RequestMapping("/gk/downloadPolicy")
public class GkDownloadPolicyController extends BaseController
{
    private static final String PREFIX = "gk/downloadPolicy";

    @Autowired
    private IGkDownloadPolicyService policyService;

    @Autowired
    private IGkOnlineDownloadService onlineDownloadService;

    @RequiresPermissions("gk:downloadPolicy:view")
    @GetMapping()
    public String policy()
    {
        return PREFIX + "/policy";
    }

    @RequiresPermissions("gk:downloadPolicy:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkDownloadPolicy policy)
    {
        startPage();
        List<GkDownloadPolicy> list = policyService.selectPolicyList(policy);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:downloadPolicy:add")
    @GetMapping("/add")
    public String add()
    {
        return PREFIX + "/add";
    }

    @RequiresPermissions("gk:downloadPolicy:add")
    @Log(title = "下载策略", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkDownloadPolicy policy)
    {
        policy.setCreateBy(getLoginName());
        policy.setUpdateBy(getLoginName());
        return toAjax(policyService.insertPolicy(policy));
    }

    @RequiresPermissions("gk:downloadPolicy:edit")
    @GetMapping("/edit/{policyId}")
    public String edit(@PathVariable("policyId") Long policyId, ModelMap mmap)
    {
        mmap.put("policy", policyService.selectPolicyById(policyId));
        return PREFIX + "/edit";
    }

    @RequiresPermissions("gk:downloadPolicy:edit")
    @Log(title = "下载策略", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkDownloadPolicy policy)
    {
        policy.setUpdateBy(getLoginName());
        return toAjax(policyService.updatePolicy(policy));
    }

    @RequiresPermissions("gk:downloadPolicy:remove")
    @Log(title = "下载策略", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(policyService.deletePolicyByIds(ids));
    }

    @RequiresPermissions("gk:downloadPolicy:view")
    @GetMapping("/quark")
    public String quark(ModelMap mmap)
    {
        Map<String, String> settings = onlineDownloadService.getQuarkSettings();
        mmap.put("quarkEnabled", settings.get("quarkEnabled"));
        mmap.put("quarkEndpoint", settings.get("quarkEndpoint"));
        mmap.put("quarkAuth", settings.get("quarkAuth"));
        mmap.put("quarkCookie", settings.get("quarkCookie"));
        mmap.put("quarkUserAgent", settings.get("quarkUserAgent"));
        mmap.put("quarkTimeoutMs", settings.get("quarkTimeoutMs"));
        mmap.put("quarkAuthEncryptKey", settings.get("quarkAuthEncryptKey"));
        return PREFIX + "/quark";
    }

    @RequiresPermissions("gk:downloadPolicy:edit")
    @Log(title = "夸克解析配置", businessType = BusinessType.UPDATE)
    @PostMapping("/quark/save")
    @ResponseBody
    public AjaxResult saveQuarkSettings(
        @RequestParam(value = "quarkEnabled", required = false) String quarkEnabled,
        @RequestParam(value = "quarkEndpoint", required = false) String quarkEndpoint,
        @RequestParam(value = "quarkAuth", required = false) String quarkAuth,
        @RequestParam(value = "quarkCookie", required = false) String quarkCookie,
        @RequestParam(value = "quarkUserAgent", required = false) String quarkUserAgent,
        @RequestParam(value = "quarkTimeoutMs", required = false) String quarkTimeoutMs,
        @RequestParam(value = "quarkAuthEncryptKey", required = false) String quarkAuthEncryptKey)
    {
        Map<String, String> settings = new LinkedHashMap<String, String>();
        settings.put("quarkEnabled", quarkEnabled);
        settings.put("quarkEndpoint", quarkEndpoint);
        settings.put("quarkAuth", quarkAuth);
        settings.put("quarkCookie", quarkCookie);
        settings.put("quarkUserAgent", quarkUserAgent);
        settings.put("quarkTimeoutMs", quarkTimeoutMs);
        settings.put("quarkAuthEncryptKey", quarkAuthEncryptKey);
        onlineDownloadService.saveQuarkSettings(settings, getLoginName());
        return AjaxResult.success("夸克解析配置已保存");
    }

    @RequiresPermissions("gk:downloadPolicy:edit")
    @PostMapping("/quark/importHeaders")
    @ResponseBody
    public AjaxResult importQuarkHeaders(@RequestParam(value = "rawHeaders", required = false) String rawHeaders)
    {
        Map<String, String> extracted = onlineDownloadService.extractHeadersFromRawText(rawHeaders);
        String cookie = extracted.get("cookie");
        String userAgent = extracted.get("userAgent");
        if ((cookie == null || cookie.isEmpty()) && (userAgent == null || userAgent.isEmpty()))
        {
            return AjaxResult.error("没有识别到 Cookie 或 User-Agent，请粘贴完整请求头后再试。").put("data", extracted);
        }
        return AjaxResult.success("请求头解析完成", extracted);
    }

    @RequiresPermissions("gk:downloadPolicy:edit")
    @PostMapping("/quark/createImportToken")
    @ResponseBody
    public AjaxResult createQuarkImportToken()
    {
        String token = onlineDownloadService.createQuarkImportToken(getLoginName());
        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("token", token);
        payload.put("expiresInSeconds", 600);
        return AjaxResult.success("导入令牌已生成", payload);
    }

    @RequiresPermissions("gk:downloadPolicy:view")
    @PostMapping("/quark/shellConfig")
    @ResponseBody
    public AjaxResult createQuarkShellConfig(HttpServletRequest request)
    {
        String token = onlineDownloadService.createQuarkImportToken(getLoginName());
        String baseUrl = request.getScheme() + "://" + request.getServerName()
            + ((request.getServerPort() == 80 || request.getServerPort() == 443) ? "" : ":" + request.getServerPort())
            + request.getContextPath();
        String captureUrl = baseUrl + "/api/download/quark/capture/json/";
        String helperDownloadUrl = baseUrl + "/api/download/quark/shell-package/";
        String customUri = "guokequarklogin://login?token="
            + urlEncode(token)
            + "&capture="
            + urlEncode(captureUrl)
            + "&loginUrl="
            + urlEncode("https://pan.quark.cn/list#/list/all");

        Map<String, Object> payload = new LinkedHashMap<String, Object>();
        payload.put("token", token);
        payload.put("captureUrl", captureUrl);
        payload.put("helperDownloadUrl", helperDownloadUrl);
        payload.put("customUri", customUri);
        payload.put("expiresInSeconds", 600);
        return AjaxResult.success("登录壳配置已生成", payload);
    }

    @RequiresPermissions("gk:downloadPolicy:view")
    @PostMapping("/quark/status")
    @ResponseBody
    public AjaxResult quarkParserStatus()
    {
        Map<String, Object> payload = onlineDownloadService.getQuarkParserStatus();
        if (Boolean.TRUE.equals(payload.get("healthy")))
        {
            return AjaxResult.success("解析服务运行正常", payload);
        }
        return AjaxResult.error(String.valueOf(payload.get("message"))).put("data", payload);
    }

    @RequiresPermissions("gk:downloadPolicy:edit")
    @PostMapping("/quark/test")
    @ResponseBody
    public AjaxResult testQuarkSettings(@RequestParam("shareUrl") String shareUrl)
    {
        GkOnlineDownloadResult result = onlineDownloadService.testQuarkAdapter(shareUrl);
        if (result.isAvailable())
        {
            return AjaxResult.success("解析成功", result);
        }
        return AjaxResult.error(result.getDetail()).put("data", result);
    }

    private String urlEncode(String value)
    {
        try
        {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.name());
        }
        catch (Exception ex)
        {
            return value;
        }
    }
}
