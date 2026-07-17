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
import org.springframework.web.bind.annotation.ResponseBody;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.GkRankingBoard;
import com.ruoyi.system.domain.GkRankingEntry;
import com.ruoyi.system.service.IGkRankingBoardService;
import com.ruoyi.system.service.IGkRankingEntryService;

@Controller
@RequestMapping("/gk/rankingBoard")
public class GkRankingBoardController extends BaseController
{
    private final String prefix = "gk/rankingBoard";

    @Autowired
    private IGkRankingBoardService rankingBoardService;

    @Autowired
    private IGkRankingEntryService rankingEntryService;

    @RequiresPermissions("gk:rankingBoard:view")
    @GetMapping()
    public String rankingBoard()
    {
        return prefix + "/rankingBoard";
    }

    @RequiresPermissions("gk:rankingBoard:list")
    @PostMapping("/list")
    @ResponseBody
    public TableDataInfo list(GkRankingBoard board)
    {
        startPage();
        List<GkRankingBoard> list = rankingBoardService.selectRankingBoardList(board);
        return getDataTable(list);
    }

    @RequiresPermissions("gk:rankingBoard:add")
    @GetMapping("/add")
    public String add()
    {
        return prefix + "/add";
    }

    @RequiresPermissions("gk:rankingBoard:add")
    @Log(title = "Ranking Board", businessType = BusinessType.INSERT)
    @PostMapping("/add")
    @ResponseBody
    public AjaxResult addSave(GkRankingBoard board)
    {
        normalizeBoard(board);
        board.setCreateBy(getLoginName());
        board.setUpdateBy(getLoginName());
        return toAjax(rankingBoardService.insertRankingBoard(board));
    }

    @RequiresPermissions("gk:rankingBoard:edit")
    @GetMapping("/edit/{boardId}")
    public String edit(@PathVariable("boardId") Long boardId, ModelMap mmap)
    {
        GkRankingBoard board = rankingBoardService.selectRankingBoardById(boardId);
        if (board == null)
        {
            return "redirect:/gk/rankingBoard";
        }
        mmap.put("board", board);
        return prefix + "/edit";
    }

    @RequiresPermissions("gk:rankingBoard:edit")
    @Log(title = "Ranking Board", businessType = BusinessType.UPDATE)
    @PostMapping("/edit")
    @ResponseBody
    public AjaxResult editSave(GkRankingBoard board)
    {
        normalizeBoard(board);
        board.setUpdateBy(getLoginName());
        return toAjax(rankingBoardService.updateRankingBoard(board));
    }

    @RequiresPermissions("gk:rankingBoard:remove")
    @Log(title = "Ranking Board", businessType = BusinessType.DELETE)
    @PostMapping("/remove")
    @ResponseBody
    public AjaxResult remove(String ids)
    {
        for (Long boardId : Convert.toLongArray(ids))
        {
            GkRankingEntry query = new GkRankingEntry();
            query.setBoardId(boardId);
            if (!rankingEntryService.selectRankingEntryList(query).isEmpty())
            {
                return AjaxResult.error("Please remove ranking entries before deleting the board.");
            }
        }
        return toAjax(rankingBoardService.deleteRankingBoardByIds(ids));
    }

    private void normalizeBoard(GkRankingBoard board)
    {
        if (StringUtils.isBlank(board.getPublishStartAt()))
        {
            board.setPublishStartAt(null);
        }
        if (StringUtils.isBlank(board.getPublishEndAt()))
        {
            board.setPublishEndAt(null);
        }
        if (StringUtils.isBlank(board.getCoverUrl()))
        {
            board.setCoverUrl(null);
        }
        if (StringUtils.isBlank(board.getDescription()))
        {
            board.setDescription(null);
        }
    }
}
