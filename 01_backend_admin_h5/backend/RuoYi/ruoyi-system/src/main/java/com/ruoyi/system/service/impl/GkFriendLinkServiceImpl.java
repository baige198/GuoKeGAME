package com.ruoyi.system.service.impl;

import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import com.ruoyi.common.core.text.Convert;
import com.ruoyi.system.domain.GkFriendLink;
import com.ruoyi.system.mapper.GkFriendLinkMapper;
import com.ruoyi.system.service.IGkFriendLinkService;

@Service
public class GkFriendLinkServiceImpl implements IGkFriendLinkService
{
    @Autowired
    private GkFriendLinkMapper friendLinkMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @PostConstruct
    public void ensureFriendLinkRuntime()
    {
        ensureFriendLinkTable();
        ensureFriendLinkMenus();
    }

    @Override
    public GkFriendLink selectFriendLinkById(Long linkId)
    {
        return friendLinkMapper.selectFriendLinkById(linkId);
    }

    @Override
    public List<GkFriendLink> selectFriendLinkList(GkFriendLink friendLink)
    {
        return friendLinkMapper.selectFriendLinkList(friendLink);
    }

    @Override
    public List<GkFriendLink> selectActiveFriendLinkList()
    {
        return friendLinkMapper.selectActiveFriendLinkList();
    }

    @Override
    public int insertFriendLink(GkFriendLink friendLink)
    {
        normalize(friendLink);
        return friendLinkMapper.insertFriendLink(friendLink);
    }

    @Override
    public int updateFriendLink(GkFriendLink friendLink)
    {
        normalize(friendLink);
        return friendLinkMapper.updateFriendLink(friendLink);
    }

    @Override
    public int deleteFriendLinkByIds(String ids)
    {
        return friendLinkMapper.deleteFriendLinkByIds(Convert.toStrArray(ids));
    }

    private void normalize(GkFriendLink friendLink)
    {
        friendLink.setLinkName(StringUtils.trimToEmpty(friendLink.getLinkName()));
        friendLink.setLinkUrl(StringUtils.trimToEmpty(friendLink.getLinkUrl()));
        friendLink.setStatus(StringUtils.defaultIfBlank(friendLink.getStatus(), "0"));
        if (friendLink.getSortOrder() == null)
        {
            friendLink.setSortOrder(0);
        }
    }

    private void ensureFriendLinkTable()
    {
        jdbcTemplate.execute("create table if not exists gk_friend_link ("
            + "link_id bigint not null auto_increment primary key,"
            + "link_name varchar(80) not null,"
            + "link_url varchar(500) not null,"
            + "status char(1) not null default '0',"
            + "sort_order int not null default 0,"
            + "create_by varchar(64) default '',"
            + "create_time datetime null,"
            + "update_by varchar(64) default '',"
            + "update_time datetime null,"
            + "remark varchar(500) default '',"
            + "key idx_gk_friend_link_status (status),"
            + "key idx_gk_friend_link_sort (sort_order)"
            + ") engine=InnoDB default charset=utf8mb4 collate=utf8mb4_general_ci");
    }

    private void ensureFriendLinkMenus()
    {
        try
        {
            jdbcTemplate.update("insert into sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) "
                + "select 2224, '友情链接', 2200, 4, '/gk/friendLink', '', 'C', '0', '1', 'gk:friendLink:view', 'fa fa-link', 'codex', now(), 'H5友情链接管理' "
                + "where not exists (select 1 from sys_menu where menu_id = 2224)");
            jdbcTemplate.update("update sys_menu set menu_name = '友情链接', parent_id = 2200, order_num = 4, url = '/gk/friendLink', menu_type = 'C', visible = '0', is_refresh = '1', perms = 'gk:friendLink:view', icon = 'fa fa-link' where menu_id = 2224");
            ensurePermissionMenu(2225L, "友情链接查询", 1, "gk:friendLink:list");
            ensurePermissionMenu(2226L, "友情链接新增", 2, "gk:friendLink:add");
            ensurePermissionMenu(2227L, "友情链接修改", 3, "gk:friendLink:edit");
            ensurePermissionMenu(2228L, "友情链接删除", 4, "gk:friendLink:remove");
        }
        catch (Exception ignored)
        {
        }
    }

    private void ensurePermissionMenu(Long menuId, String menuName, int orderNum, String perms)
    {
        jdbcTemplate.update("insert into sys_menu (menu_id, menu_name, parent_id, order_num, url, target, menu_type, visible, is_refresh, perms, icon, create_by, create_time, remark) "
            + "select ?, ?, 2224, ?, '#', '', 'F', '0', '1', ?, '#', 'codex', now(), '' "
            + "where not exists (select 1 from sys_menu where menu_id = ?)",
            menuId, menuName, Integer.valueOf(orderNum), perms, menuId);
    }
}
