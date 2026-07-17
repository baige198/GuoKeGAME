package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkAutoFillRecord;
import com.ruoyi.system.domain.GkGame;

public interface IGkAutoFillRecordService
{
    GkAutoFillRecord selectLatestAutoFillRecordByGameId(Long gameId);
    List<GkAutoFillRecord> selectAutoFillRecordListByGameId(Long gameId);
    int markConfirmed(Long gameId, String operator, String reviewNote);
    int requeueFill(Long gameId, GkGame game, String operator);
}
