package com.ruoyi.web.controller.gk;

import java.util.List;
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
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.GkGame;
import com.ruoyi.system.domain.GkRankingBoard;
import com.ruoyi.system.domain.GkRankingEntry;
import com.ruoyi.system.service.IGkGameService;
import com.ruoyi.system.service.IGkRankingBoardService;
import com.ruoyi.system.service.IGkRankingEntryService;

@Controller
@RequestMapping("/gk/rankingEntry")
public class GkRankingEntryController extends BaseController
{
    private final String prefix = "gk/rankingEntry";

    @Autowired
    private IGkRankingEntryService rankingEntryService;

    @Autowired
    private IGkRankingBoardService rankingBoardService;

    @Autowired
    private IGkGameService gameService;

    @RequiresPermissions("gk:rankingEntry:view")
    @GetMapping()
    public String rankingEntry(@RequestParam(value = "boardId", required = false) Long boardId, ModelMap mmap)
    {
        mmap.put("boardId", boardId);
        if (boardId != null)
        {
            GkRankingBoard board = rankingBoardService.selectRankingBoardById(boardId);
            mmap.put("boardName", board != null ? board.getBoardName() : "");
        }
        return prefix + "/rankingEntry";
    }

    @RequiresPermissions("gk:rankingEntry:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkRankingEntry entry)
    {
        rankingEntryService.syncAlgorithmRankingEntries();
        startPage();
        List<GkRankingEntry> list = rankingEntryService.selectRankingEntryList(entry);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:rankingEntry:add")
    @GetMapping("/add")
    public String add(@RequestParam(value = "boardId", required = false) Long boardId, ModelMap mmap)
    {
        mmap.put("boards", rankingBoardService.selectRankingBoardList(new GkRankingBoard()));
        mmap.put("games", gameService.selectGameList(new GkGame()));
        mmap.put("selectedBoardId", boardId);
        return prefix + "/add";
    }

    @RequiresPermissions("gk:rankingEntry:add")
    @Log(title = "榜单条目", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkRankingEntry entry)
    {
        normalizeEntry(entry);
        entry.setCreateBy(getLoginName());
        entry.setUpdateBy(getLoginName());
        return toAjax(rankingEntryService.insertRankingEntry(entry));
    }

    @RequiresPermissions("gk:rankingEntry:edit")
    @GetMapping("/edit/{entryId}")
    public String edit(@PathVariable("entryId") Long entryId, ModelMap mmap)
    {
        GkRankingEntry entry = rankingEntryService.selectRankingEntryById(entryId);
        if (entry == null)
        {
            return "redirect:/gk/rankingEntry";
        }
        mmap.put("entry", entry);
        mmap.put("boards", rankingBoardService.selectRankingBoardList(new GkRankingBoard()));
        mmap.put("games", gameService.selectGameList(new GkGame()));
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:rankingEntry:edit")
    @Log(title = "榜单条目", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkRankingEntry entry)
    {
        normalizeEntry(entry);
        entry.setUpdateBy(getLoginName());
        return toAjax(rankingEntryService.updateRankingEntry(entry));
    }

    @RequiresPermissions("gk:rankingEntry:remove")
    @Log(title = "榜单条目", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        return toAjax(rankingEntryService.deleteRankingEntryByIds(ids));
    }

    private void normalizeEntry(GkRankingEntry entry)
    {
        if (StringUtils.isBlank(entry.getEffectiveAt()))
        {
            entry.setEffectiveAt(null);
        }
        if (StringUtils.isBlank(entry.getDisplayCoverUrl()))
        {
            entry.setDisplayCoverUrl(null);
        }
        if (StringUtils.isBlank(entry.getDisplayScene()))
        {
            entry.setDisplayScene("main");
        }
        if (StringUtils.isBlank(entry.getRecommendText()))
        {
            entry.setRecommendText(null);
        }
    }
}
