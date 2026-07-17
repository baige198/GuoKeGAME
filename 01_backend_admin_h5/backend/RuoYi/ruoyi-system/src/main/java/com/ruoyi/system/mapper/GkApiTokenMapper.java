package com.ruoyi.system.mapper;

import java.util.Date;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import com.ruoyi.system.domain.GkApiToken;

public interface GkApiTokenMapper
{
    @Select("select token_id as tokenId, user_id as userId, token_value as tokenValue, status, ip_addr as ipAddr,"
        + " device_info as deviceInfo, last_access_at as lastAccessAt, expire_at as expireAt, create_time as createTime"
        + " from gk_api_token where token_value = #{tokenValue} limit 1")
    GkApiToken selectByTokenValue(@Param("tokenValue") String tokenValue);

    @Insert("insert into gk_api_token (user_id, token_value, status, ip_addr, device_info, last_access_at, expire_at, create_time)"
        + " values (#{userId}, #{tokenValue}, #{status}, #{ipAddr}, #{deviceInfo}, #{lastAccessAt}, #{expireAt}, now())")
    int insertToken(GkApiToken token);

    @Update("update gk_api_token set last_access_at = #{lastAccessAt}, ip_addr = #{ipAddr}, device_info = #{deviceInfo}"
        + " where token_id = #{tokenId}")
    int touchToken(@Param("tokenId") Long tokenId, @Param("lastAccessAt") Date lastAccessAt,
        @Param("ipAddr") String ipAddr, @Param("deviceInfo") String deviceInfo);

    @Delete("delete from gk_api_token where token_value = #{tokenValue}")
    int deleteByTokenValue(@Param("tokenValue") String tokenValue);

    @Delete("delete from gk_api_token where user_id = #{userId}")
    int deleteByUserId(@Param("userId") Long userId);

    @Delete("delete from gk_api_token where expire_at is not null and expire_at < now()")
    int deleteExpiredTokens();
}
