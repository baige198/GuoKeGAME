package com.ruoyi.web.controller.api;

import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/player")
public class ApiPlayerController extends ApiBaseController
{
    @Autowired
    private IGkFrontApiService gkFrontApiService;

    @GetMapping("/overview/")
    public ResponseEntity<?> overview(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.buildPlayerOverview(user.getUserId()));
    }

    @GetMapping("/library/")
    public ResponseEntity<?> library(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.buildPlayerLibrary(user.getUserId()));
    }

    @GetMapping("/favorites/")
    public ResponseEntity<?> favorites(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.buildPlayerFavorites(user.getUserId()));
    }

    @PostMapping("/favorites/toggle/")
    public ResponseEntity<?> toggleFavorite(@RequestBody Map<String, Object> payload, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        Long gameId = longValue(payload, "game_id");
        if (gameId == null)
        {
            return badRequest("game_id is required.");
        }
        return ResponseEntity.ok(gkFrontApiService.toggleFavorite(user.getUserId(), gameId));
    }

    @GetMapping("/checkin/")
    public ResponseEntity<?> checkinStatus(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.buildDailyCheckin(user.getUserId()));
    }

    @PostMapping("/checkin/")
    public ResponseEntity<?> checkin(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.performDailyCheckin(user.getUserId()));
    }

    @PostMapping("/library/queue/")
    public ResponseEntity<?> queueGame(@RequestBody Map<String, Object> payload, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        Long gameId = longValue(payload, "game_id");
        if (gameId == null)
        {
            return badRequest("game_id is required.");
        }
        return ResponseEntity.ok(gkFrontApiService.queueLibraryGame(user.getUserId(), gameId));
    }

    @PostMapping("/library/{gameId}/action/")
    public ResponseEntity<?> libraryAction(@PathVariable("gameId") Long gameId, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.advanceLibraryGame(user.getUserId(), gameId));
    }

    @GetMapping("/notifications/")
    public ResponseEntity<?> notifications(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.buildPlayerNotifications(user.getUserId()));
    }

    @GetMapping("/notification-settings/")
    public ResponseEntity<?> notificationSettings(HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.buildNotificationSettings(user.getUserId()));
    }

    @PostMapping("/notification-settings/")
    public ResponseEntity<?> updateNotificationSettings(@RequestBody Map<String, Object> payload, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.updateNotificationSettings(user.getUserId(), payload));
    }

    @PostMapping("/notifications/{noticeId}/read/")
    public ResponseEntity<?> markRead(@PathVariable("noticeId") Long noticeId, HttpServletRequest request)
    {
        SysUser user = getCurrentUser(request);
        if (user == null)
        {
            return unauthorized();
        }
        return ResponseEntity.ok(gkFrontApiService.markNotificationRead(user.getUserId(), noticeId));
    }

    private Long longValue(Map<String, Object> payload, String key)
    {
        if (payload == null || payload.get(key) == null)
        {
            return null;
        }
        try
        {
            return Long.valueOf(String.valueOf(payload.get(key)));
        }
        catch (NumberFormatException ex)
        {
            return null;
        }
    }
}
