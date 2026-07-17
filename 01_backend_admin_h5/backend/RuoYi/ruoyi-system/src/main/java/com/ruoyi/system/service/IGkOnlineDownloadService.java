package com.ruoyi.system.service;

import java.util.Map;
import com.ruoyi.system.domain.GkOnlineDownloadResult;

public interface IGkOnlineDownloadService
{
    GkOnlineDownloadResult prepareDownload(String sourceUrl);

    GkOnlineDownloadResult prepareQuarkPackageDownload(String sourceUrl);

    GkOnlineDownloadResult testQuarkAdapter(String shareUrl);

    Map<String, String> getQuarkSettings();

    void saveQuarkSettings(Map<String, String> settings, String operator);

    Map<String, String> extractHeadersFromRawText(String rawText);

    String createQuarkImportToken(String operator);

    boolean importQuarkCookieByToken(String token, String cookie, String userAgent, String cookieBundles);

    Map<String, Object> getQuarkParserStatus();
}
