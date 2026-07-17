package com.ruoyi.web.controller.gk;

import java.util.List;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.ModelMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.SysConfig;
import com.ruoyi.system.service.ISysConfigService;

@Controller
@RequestMapping("/gk/qrManage")
public class GkQrManageController extends BaseController
{
    private static final String PREFIX = "gk/qrManage";

    private static final String KEY_OFFICIAL_TITLE = "gk.h5.footer.officialQrTitle";
    private static final String KEY_OFFICIAL_DESC = "gk.h5.footer.officialQrDesc";
    private static final String KEY_OFFICIAL_URL = "gk.h5.footer.officialQrUrl";
    private static final String KEY_OPERATOR_TITLE = "gk.h5.footer.operatorQrTitle";
    private static final String KEY_OPERATOR_DESC = "gk.h5.footer.operatorQrDesc";
    private static final String KEY_OPERATOR_URL = "gk.h5.footer.operatorQrUrl";

    @Autowired
    private ISysConfigService sysConfigService;

    @RequiresPermissions("gk:qrManage:view")
    @GetMapping()
    public String qrManage(ModelMap mmap)
    {
        mmap.put("officialQrTitle", getConfig(KEY_OFFICIAL_TITLE, "官方公众号"));
        mmap.put("officialQrDesc", getConfig(KEY_OFFICIAL_DESC, "扫码关注上新、活动和重点推荐。"));
        mmap.put("officialQrUrl", getConfig(KEY_OFFICIAL_URL, "/img/qr_code.png"));
        mmap.put("operatorQrTitle", getConfig(KEY_OPERATOR_TITLE, "运营服务"));
        mmap.put("operatorQrDesc", getConfig(KEY_OPERATOR_DESC, "联系运营，获取合作对接与使用支持。"));
        mmap.put("operatorQrUrl", getConfig(KEY_OPERATOR_URL, ""));
        return PREFIX + "/qrManage";
    }

    @RequiresPermissions("gk:qrManage:edit")
    @Log(title = "二维码管理", businessType = BusinessType.UPDATE)
    @PostMapping("/save")
    @ResponseBody
    public AjaxResult save(@RequestParam(value = "officialQrTitle", required = false) String officialQrTitle,
        @RequestParam(value = "officialQrDesc", required = false) String officialQrDesc,
        @RequestParam(value = "officialQrUrl", required = false) String officialQrUrl,
        @RequestParam(value = "operatorQrTitle", required = false) String operatorQrTitle,
        @RequestParam(value = "operatorQrDesc", required = false) String operatorQrDesc,
        @RequestParam(value = "operatorQrUrl", required = false) String operatorQrUrl)
    {
        String loginName = getLoginName();
        upsertConfig(KEY_OFFICIAL_TITLE, "H5底部官方二维码标题", normalizeText(officialQrTitle), loginName, "H5底部栏官方二维码标题");
        upsertConfig(KEY_OFFICIAL_DESC, "H5底部官方二维码说明", normalizeText(officialQrDesc), loginName, "H5底部栏官方二维码说明");
        upsertConfig(KEY_OFFICIAL_URL, "H5底部官方二维码图片", normalizeUrl(officialQrUrl), loginName, "H5底部栏官方二维码图片地址");
        upsertConfig(KEY_OPERATOR_TITLE, "H5底部运营二维码标题", normalizeText(operatorQrTitle), loginName, "H5底部栏运营二维码标题");
        upsertConfig(KEY_OPERATOR_DESC, "H5底部运营二维码说明", normalizeText(operatorQrDesc), loginName, "H5底部栏运营二维码说明");
        upsertConfig(KEY_OPERATOR_URL, "H5底部运营二维码图片", normalizeUrl(operatorQrUrl), loginName, "H5底部栏运营二维码图片地址");
        sysConfigService.resetConfigCache();
        return AjaxResult.success("二维码配置已更新");
    }

    private void upsertConfig(String configKey, String configName, String configValue, String operator, String remark)
    {
        SysConfig existing = findConfigByKey(configKey);
        if (existing == null)
        {
            SysConfig created = new SysConfig();
            created.setConfigName(configName);
            created.setConfigKey(configKey);
            created.setConfigValue(StringUtils.defaultString(configValue));
            created.setConfigType("N");
            created.setCreateBy(operator);
            created.setUpdateBy(operator);
            created.setRemark(remark);
            sysConfigService.insertConfig(created);
            return;
        }
        existing.setConfigName(configName);
        existing.setConfigValue(StringUtils.defaultString(configValue));
        existing.setConfigType("N");
        existing.setUpdateBy(operator);
        existing.setRemark(remark);
        sysConfigService.updateConfig(existing);
    }

    private SysConfig findConfigByKey(String configKey)
    {
        SysConfig query = new SysConfig();
        query.setConfigKey(configKey);
        List<SysConfig> configs = sysConfigService.selectConfigList(query);
        if (configs == null || configs.isEmpty())
        {
            return null;
        }
        return configs.get(0);
    }

    private String getConfig(String key, String fallback)
    {
        return StringUtils.defaultIfBlank(sysConfigService.selectConfigByKey(key), fallback);
    }

    private String normalizeText(String value)
    {
        return StringUtils.defaultString(StringUtils.trimToEmpty(value));
    }

    private String normalizeUrl(String value)
    {
        return StringUtils.defaultString(StringUtils.trimToEmpty(value));
    }
}
