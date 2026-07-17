package com.ruoyi.system.service.impl;

import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson.JSON;
import com.ruoyi.system.domain.GkAutoFillRecord;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkScrapePayload;
import com.ruoyi.system.mapper.GkAutoFillRecordMapper;
import com.ruoyi.system.service.IGkAutoFillRecordService;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkSingleScrapeService;

@Service
public class GkAutoFillRecordServiceImpl implements IGkAutoFillRecordService
{
    @Autowired
    private GkAutoFillRecordMapper autoFillRecordMapper;

    @Autowired
    private IGkGameService gameService;

    @Autowired
    private IGkSingleScrapeService singleScrapeService;

    @Override
    public GkAutoFillRecord selectLatestAutoFillRecordByGameId(Long gameId)
    {
        return autoFillRecordMapper.selectLatestAutoFillRecordByGameId(gameId);
    }

    @Override
    public List<GkAutoFillRecord> selectAutoFillRecordListByGameId(Long gameId)
    {
        return autoFillRecordMapper.selectAutoFillRecordListByGameId(gameId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int markConfirmed(Long gameId, String operator, String reviewNote)
    {
        GkAutoFillRecord latest = autoFillRecordMapper.selectLatestAutoFillRecordByGameId(gameId);
        if (latest == null)
        {
            return 0;
        }

        GkScrapePayload payload = parsePayload(latest.getFillResultJson());
        if (payload != null)
        {
            gameService.applyScrapePayloadToGame(gameId, payload, operator);
        }

        autoFillRecordMapper.updateAutoFillRecordStatus(
            latest.getFillRecordId(),
            "confirmed",
            "confirmed",
            StringUtils.defaultIfBlank(reviewNote, "已由后台人工确认并应用候选结果"),
            operator);
        return gameService.updateGameAutoFillStatus(gameId, "confirmed", operator);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int requeueFill(Long gameId, GkGame game, String operator)
    {
        GkScrapePayload payload = null;
        if ("site_scrape".equals(game.getSourceType()) && game.getSourceSiteId() != null && StringUtils.isNotBlank(game.getSourceUrl()))
        {
            payload = singleScrapeService.scrapeDetail(game.getSourceSiteId(), game.getSourceUrl());
            gameService.applyScrapePayloadToGame(gameId, payload, operator);
        }

        GkAutoFillRecord latest = autoFillRecordMapper.selectLatestAutoFillRecordByGameId(gameId);
        if (latest == null)
        {
            GkAutoFillRecord record = new GkAutoFillRecord();
            record.setGameId(gameId);
            record.setSourceMode(StringUtils.defaultIfBlank(game.getSourceType(), "manual_autofill"));
            record.setSourceSiteId(game.getSourceSiteId());
            record.setInputName(game.getGameName());
            record.setInputDownloadUrl(game.getPrimaryDownloadUrl());
            record.setInputSourceUrl(game.getSourceUrl());
            record.setInputKeyword(game.getSourceKeyword());
            record.setMatchedUrl(payload != null ? payload.getMatchedUrl() : game.getSourceUrl());
            record.setFillResultJson(payload != null ? JSON.toJSONString(payload) : null);
            record.setFillStatus(payload != null ? "scraped" : "pending");
            record.setReviewStatus("pending");
            record.setReviewNote(payload != null ? "已重新抓取详情页并生成新的候选结果" : "已重新发起补全");
            record.setCreateBy(operator);
            record.setUpdateBy(operator);
            autoFillRecordMapper.insertAutoFillRecord(record);
        }
        else
        {
            latest.setMatchedUrl(payload != null ? payload.getMatchedUrl() : game.getSourceUrl());
            latest.setFillResultJson(payload != null ? JSON.toJSONString(payload) : latest.getFillResultJson());
            latest.setFillStatus(payload != null ? "scraped" : "pending");
            latest.setReviewStatus("pending");
            latest.setReviewNote(payload != null ? "已重新抓取详情页并生成新的候选结果" : "已重新发起补全");
            latest.setUpdateBy(operator);
            autoFillRecordMapper.updateAutoFillRecord(latest);
        }

        return gameService.updateGameAutoFillStatus(gameId, payload != null ? "pending_confirm" : "pending", operator);
    }

    private GkScrapePayload parsePayload(String fillResultJson)
    {
        if (StringUtils.isBlank(fillResultJson))
        {
            return null;
        }
        return JSON.parseObject(fillResultJson, GkScrapePayload.class);
    }

}
