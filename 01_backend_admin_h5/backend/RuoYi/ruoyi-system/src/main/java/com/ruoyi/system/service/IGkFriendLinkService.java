package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkFriendLink;

public interface IGkFriendLinkService
{
    GkFriendLink selectFriendLinkById(Long linkId);
    List<GkFriendLink> selectFriendLinkList(GkFriendLink friendLink);
    List<GkFriendLink> selectActiveFriendLinkList();
    int insertFriendLink(GkFriendLink friendLink);
    int updateFriendLink(GkFriendLink friendLink);
    int deleteFriendLinkByIds(String ids);
}
