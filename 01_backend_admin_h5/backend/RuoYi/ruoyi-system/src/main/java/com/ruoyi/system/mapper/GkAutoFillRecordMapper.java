package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.GkAutoFillRecord;

public interface GkAutoFillRecordMapper
{
    GkAutoFillRecord selectLatestAutoFillRecordByGameId(Long gameId);
    List<GkAutoFillRecord> selectAutoFillRecordListByGameId(Long gameId);
    GkAutoFillRecord selectAutoFillRecordById(Long fillRecordId);
    int insertAutoFillRecord(GkAutoFillRecord autoFillRecord);
    int updateAutoFillRecord(GkAutoFillRecord autoFillRecord);
    int deleteAutoFillRecordByGameId(Long gameId);
    int updateAutoFillRecordStatus(@Param("fillRecordId") Long fillRecordId, @Param("fillStatus") String fillStatus,
        @Param("reviewStatus") String reviewStatus, @Param("reviewNote") String reviewNote, @Param("updateBy") String updateBy);
}
