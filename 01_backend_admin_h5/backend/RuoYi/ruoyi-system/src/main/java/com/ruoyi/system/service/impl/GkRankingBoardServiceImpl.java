package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkRankingBoard;
import com.ruoyi.system.mapper.GkRankingBoardMapper;
import com.ruoyi.system.service.IGkRankingBoardService;

@Service
public class GkRankingBoardServiceImpl implements IGkRankingBoardService
{
    @Autowired
    private GkRankingBoardMapper rankingBoardMapper;

    @Override
    public GkRankingBoard selectRankingBoardById(Long boardId) { return rankingBoardMapper.selectRankingBoardById(boardId); }
    @Override
    public List<GkRankingBoard> selectRankingBoardList(GkRankingBoard board) { return rankingBoardMapper.selectRankingBoardList(board); }
    @Override
    public int insertRankingBoard(GkRankingBoard board) { return rankingBoardMapper.insertRankingBoard(board); }
    @Override
    public int updateRankingBoard(GkRankingBoard board) { return rankingBoardMapper.updateRankingBoard(board); }
    @Override
    public int deleteRankingBoardByIds(String ids) { return rankingBoardMapper.deleteRankingBoardByIds(Convert.toStrArray(ids)); }
}
