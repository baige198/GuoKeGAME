package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GkRemoteSplash;

public interface GkRemoteSplashMapper
{
    GkRemoteSplash selectRemoteSplashById(Long splashId);
    List<GkRemoteSplash> selectRemoteSplashList(GkRemoteSplash splash);
    List<GkRemoteSplash> selectActiveRemoteSplashList();
    int insertRemoteSplash(GkRemoteSplash splash);
    int updateRemoteSplash(GkRemoteSplash splash);
    int deleteRemoteSplashByIds(String[] splashIds);
}
