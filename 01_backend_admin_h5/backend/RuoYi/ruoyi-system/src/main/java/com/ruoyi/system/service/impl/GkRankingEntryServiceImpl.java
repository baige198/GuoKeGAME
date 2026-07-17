package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkRankingBoard;
import com.ruoyi.system.domain.GkRankingEntry;
import com.ruoyi.system.mapper.GkRankingBoardMapper;
import com.ruoyi.system.mapper.GkRankingEntryMapper;
import com.ruoyi.system.service.IGkRankingEntryService;

@Service
public class GkRankingEntryServiceImpl implements IGkRankingEntryService
{
    private static final Logger log = LoggerFactory.getLogger(GkRankingEntryServiceImpl.class);
    private static final String TABLE_FRONT_GAME_STAT = "gk_front_game_stat";
    private static final int SYNC_LIMIT = 50;

    @Autowired
    private GkRankingEntryMapper rankingEntryMapper;

    @Autowired
    private GkRankingBoardMapper rankingBoardMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void syncAlgorithmRankingEntriesOnReady()
    {
        try
        {
            syncAlgorithmRankingEntries();
        }
        catch (Exception ex)
        {
            log.error("Startup sync algorithm ranking entries failed", ex);
        }
    }

    private static final class BoardConfig
    {
        private final String name;
        private final String type;
        private final String metric;
        private final int sortOrder;

        private BoardConfig(String name, String type, String metric, int sortOrder)
        {
            this.name = name;
            this.type = type;
            this.metric = metric;
            this.sortOrder = sortOrder;
        }
    }

    private static final class RankRow
    {
        private final Long gameId;
        private final BigDecimal score;

        private RankRow(Long gameId, BigDecimal score)
        {
            this.gameId = gameId;
            this.score = score;
        }
    }

    @Override
    public GkRankingEntry selectRankingEntryById(Long entryId)
    {
        return rankingEntryMapper.selectRankingEntryById(entryId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void syncAlgorithmRankingEntries()
    {
        ensureFrontGameStatTable();
        for (BoardConfig config : buildBoardConfigs())
        {
            GkRankingBoard board = ensureBoard(config);
            if (board == null || board.getBoardId() == null)
            {
                continue;
            }
            List<RankRow> rows = selectRankRows(config);
            syncBoardEntries(board.getBoardId(), rows);
            log.info("Synced algorithm ranking entries, boardType={}, boardId={}, rows={}",
                config.type, board.getBoardId(), Integer.valueOf(rows.size()));
        }
    }

    @Override
    public List<GkRankingEntry> selectRankingEntryList(GkRankingEntry entry)
    {
        return rankingEntryMapper.selectRankingEntryList(entry);
    }

    @Override
    public int insertRankingEntry(GkRankingEntry entry)
    {
        return rankingEntryMapper.insertRankingEntry(entry);
    }

    @Override
    public int updateRankingEntry(GkRankingEntry entry)
    {
        return rankingEntryMapper.updateRankingEntry(entry);
    }

    @Override
    public int deleteRankingEntryByIds(String ids)
    {
        return rankingEntryMapper.deleteRankingEntryByIds(Convert.toStrArray(ids));
    }

    private List<BoardConfig> buildBoardConfigs()
    {
        List<BoardConfig> configs = new ArrayList<BoardConfig>();
        configs.add(new BoardConfig("\u70ed\u5ea6\u4e0a\u5347", "heat_rising", "view", 1));
        configs.add(new BoardConfig("\u4e0b\u8f7d\u6700\u9ad8", "top_downloads", "transfer", 2));
        configs.add(new BoardConfig("\u53e3\u7891\u5dc5\u5cf0", "top_rated", "favorite", 3));
        return configs;
    }

    private GkRankingBoard ensureBoard(BoardConfig config)
    {
        GkRankingBoard query = new GkRankingBoard();
        query.setBoardType(config.type);
        List<GkRankingBoard> boards = rankingBoardMapper.selectRankingBoardList(query);
        if (boards != null && !boards.isEmpty())
        {
            return boards.get(0);
        }

        GkRankingBoard board = new GkRankingBoard();
        board.setBoardName(config.name);
        board.setBoardType(config.type);
        board.setDescription("\u7cfb\u7edf\u6309\u771f\u5b9e\u7528\u6237\u884c\u4e3a\u81ea\u52a8\u540c\u6b65\u7684\u7b97\u6cd5\u699c\u5355");
        board.setStatus("0");
        board.setSortOrder(config.sortOrder);
        board.setCreateBy("system");
        board.setUpdateBy("system");
        board.setRemark("auto_metric_sync");
        rankingBoardMapper.insertRankingBoard(board);
        return board;
    }

    private List<RankRow> selectRankRows(BoardConfig config)
    {
        String metricExpression;
        if ("transfer".equals(config.metric))
        {
            metricExpression = "greatest(coalesce(s.transfer_count, 0), coalesce(l.transfer_count, 0))";
        }
        else if ("favorite".equals(config.metric))
        {
            metricExpression = "coalesce(f.favorite_count, 0)";
        }
        else
        {
            metricExpression = "coalesce(s.view_count, 0)";
        }

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "select g.game_id, " + metricExpression + " as metric "
                + "from gk_game g "
                + "left join " + TABLE_FRONT_GAME_STAT + " s on s.game_id = g.game_id "
                + "left join (select game_id, count(1) as transfer_count from gk_user_library group by game_id) l on l.game_id = g.game_id "
                + "left join (select game_id, count(1) as favorite_count from gk_user_favorite group by game_id) f on f.game_id = g.game_id "
                + "where g.publish_status = 'published' "
                + "order by " + metricExpression + " desc, coalesce(g.score_value, 0) desc, g.game_id desc "
                + "limit " + SYNC_LIMIT);

        List<RankRow> result = new ArrayList<RankRow>();
        for (Map<String, Object> row : rows)
        {
            Long gameId = toLong(row.get("game_id"));
            BigDecimal score = toBigDecimal(row.get("metric"));
            if (gameId != null)
            {
                result.add(new RankRow(gameId, score == null ? BigDecimal.ZERO : score));
            }
        }
        return result;
    }

    private void syncBoardEntries(Long boardId, List<RankRow> rows)
    {
        GkRankingEntry query = new GkRankingEntry();
        query.setBoardId(boardId);
        List<GkRankingEntry> existingEntries = rankingEntryMapper.selectRankingEntryList(query);
        Map<Long, GkRankingEntry> existingByGame = new HashMap<Long, GkRankingEntry>();
        Set<Long> currentGameIds = new HashSet<Long>();

        for (GkRankingEntry existing : existingEntries)
        {
            if (existing == null || existing.getGameId() == null)
            {
                continue;
            }
            if (existingByGame.containsKey(existing.getGameId()))
            {
                deleteEntry(existing.getEntryId());
            }
            else
            {
                existingByGame.put(existing.getGameId(), existing);
            }
        }

        int rankNo = 1;
        for (RankRow row : rows)
        {
            currentGameIds.add(row.gameId);
            GkRankingEntry entry = existingByGame.get(row.gameId);
            if (entry == null)
            {
                entry = new GkRankingEntry();
                entry.setBoardId(boardId);
                entry.setGameId(row.gameId);
                entry.setRankNo(Integer.valueOf(rankNo));
                entry.setScore(row.score);
                entry.setManualWeight(Integer.valueOf(0));
                entry.setStatus("0");
                entry.setDisplayScene("main");
                entry.setCreateBy("system");
                entry.setUpdateBy("system");
                entry.setRemark("auto_metric_sync");
                rankingEntryMapper.insertRankingEntry(entry);
            }
            else
            {
                updateSyncedEntry(entry, row, rankNo);
            }
            rankNo++;
        }

        for (GkRankingEntry existing : existingEntries)
        {
            if (existing == null || existing.getEntryId() == null || existing.getGameId() == null)
            {
                continue;
            }
            if (!currentGameIds.contains(existing.getGameId()))
            {
                deleteEntry(existing.getEntryId());
            }
        }
    }

    private void updateSyncedEntry(GkRankingEntry entry, RankRow row, int rankNo)
    {
        String status = isBlank(entry.getStatus()) ? "0" : entry.getStatus();
        String displayScene = isBlank(entry.getDisplayScene()) ? "main" : entry.getDisplayScene();
        jdbcTemplate.update(
            "update gk_ranking_entry "
                + "set rank_no = ?, score = ?, status = ?, display_scene = ?, effective_at = null, "
                + "update_by = 'system', update_time = sysdate(), remark = 'auto_metric_sync' "
                + "where entry_id = ?",
            Integer.valueOf(rankNo), row.score, status, displayScene, entry.getEntryId());
    }

    private void deleteEntry(Long entryId)
    {
        if (entryId != null)
        {
            jdbcTemplate.update("delete from gk_ranking_entry where entry_id = ?", entryId);
        }
    }

    private void ensureFrontGameStatTable()
    {
        jdbcTemplate.execute("create table if not exists " + TABLE_FRONT_GAME_STAT + " ("
            + "game_id bigint not null primary key,"
            + "view_count bigint not null default 0,"
            + "transfer_count bigint not null default 0,"
            + "last_view_at datetime null,"
            + "last_transfer_at datetime null,"
            + "create_time datetime null,"
            + "update_time datetime null"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private Long toLong(Object value)
    {
        if (value instanceof Number)
        {
            return Long.valueOf(((Number) value).longValue());
        }
        if (value == null)
        {
            return null;
        }
        try
        {
            return Long.valueOf(String.valueOf(value));
        }
        catch (NumberFormatException ex)
        {
            return null;
        }
    }

    private BigDecimal toBigDecimal(Object value)
    {
        if (value instanceof BigDecimal)
        {
            return (BigDecimal) value;
        }
        if (value instanceof Number)
        {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        if (value == null)
        {
            return null;
        }
        try
        {
            return new BigDecimal(String.valueOf(value));
        }
        catch (NumberFormatException ex)
        {
            return null;
        }
    }
}
