package cn.qaiu.lz.web.controller;

import cn.qaiu.vx.core.annotaions.RouteHandler;
import cn.qaiu.vx.core.annotaions.RouteMapping;
import cn.qaiu.vx.core.enums.RouteMethod;
import io.vertx.core.json.JsonObject;

@RouteHandler("/")
public class GuokeHealthApi
{
    @RouteMapping(value = "/health", method = RouteMethod.GET, order = 0)
    public JsonObject health()
    {
        return new JsonObject()
            .put("code", 0)
            .put("status", "ok")
            .put("service", "guoke-netdisk-parser")
            .put("timestamp", System.currentTimeMillis());
    }
}
