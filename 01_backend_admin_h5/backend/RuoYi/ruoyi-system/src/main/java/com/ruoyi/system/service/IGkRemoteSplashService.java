package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GkRemoteSplash;

public interface IGkRemoteSplashService
{
    GkRemoteSplash selectRemoteSplashById(Long splashId);
    List<GkRemoteSplash> selectRemoteSplashList(GkRemoteSplash splash);
    GkRemoteSplash selectActiveRemoteSplash();
    int insertRemoteSplash(GkRemoteSplash splash);
    int updateRemoteSplash(GkRemoteSplash splash);
    int deleteRemoteSplashByIds(String ids);
}
