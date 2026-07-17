package com.ruoyi.web.controller.api;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/games")
public class ApiContentController extends ApiBaseController
{
    @Autowired
    private IGkFrontApiService gkFrontApiService;

    @GetMapping("/home/feed/")
    public ResponseEntity<?> homeFeed()
    {
        return ResponseEntity.ok(ensureHomeHeroSlides(gkFrontApiService.buildHomeFeed(null)));
    }

    @GetMapping("/site/stats/")
    public ResponseEntity<?> siteStats()
    {
        return ResponseEntity.ok(gkFrontApiService.buildHomeSiteStats());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ensureHomeHeroSlides(Map<String, Object> payload)
    {
        Map<String, Object> result = new LinkedHashMap<String, Object>(payload);
        List<Map<String, Object>> slides = new ArrayList<Map<String, Object>>();
        Object heroSlides = result.get("hero_slides");
        if (heroSlides instanceof List)
        {
            for (Object item : (List<?>) heroSlides)
            {
                if (item instanceof Map)
                {
                    slides.add(new LinkedHashMap<String, Object>((Map<String, Object>) item));
                }
            }
        }
        appendHomeHeroFallback(slides, result.get("latest_releases"), 3);
        appendHomeHeroFallback(slides, result.get("recommendation_list"), 3);
        result.put("hero_slides", slides);
        return result;
    }

    @SuppressWarnings("unchecked")
    private void appendHomeHeroFallback(List<Map<String, Object>> slides, Object source, int limit)
    {
        if (!(source instanceof List))
        {
            return;
        }
        Set<String> seen = new LinkedHashSet<String>();
        for (Map<String, Object> slide : slides)
        {
            seen.add(heroSlideKey(slide));
        }
        for (Object item : (List<?>) source)
        {
            if (slides.size() >= limit)
            {
                return;
            }
            if (!(item instanceof Map))
            {
                continue;
            }
            Map<String, Object> sourceItem = (Map<String, Object>) item;
            String key = heroSlideKey(sourceItem);
            if (seen.contains(key))
            {
                continue;
            }
            Map<String, Object> slide = new LinkedHashMap<String, Object>();
            slide.put("id", sourceItem.get("id"));
            slide.put("game_id", sourceItem.get("game_id") == null ? sourceItem.get("id") : sourceItem.get("game_id"));
            slide.put("title", sourceItem.get("title"));
            slide.put("summary", sourceItem.get("summary"));
            slide.put("label", sourceItem.get("category"));
            slide.put("image", sourceItem.get("image"));
            slide.put("theme", "primary");
            slides.add(slide);
            seen.add(key);
        }
    }

    private String heroSlideKey(Map<String, Object> item)
    {
        if (item == null)
        {
            return "";
        }
        Object id = item.get("game_id") == null ? item.get("id") : item.get("game_id");
        if (id != null && StringUtils.isNotBlank(String.valueOf(id)))
        {
            return "id:" + String.valueOf(id);
        }
        Object title = item.get("title");
        return "title:" + StringUtils.defaultString(title == null ? "" : String.valueOf(title));
    }

    @GetMapping("/rank/overview/")
    public ResponseEntity<?> rankOverview()
    {
        return ResponseEntity.ok(gkFrontApiService.buildRankOverview());
    }

    @GetMapping("/rank/hot-list/")
    public ResponseEntity<?> hotList()
    {
        return ResponseEntity.ok(gkFrontApiService.buildHotRankScenes());
    }

    @GetMapping("/search/discovery/")
    public ResponseEntity<?> searchDiscovery()
    {
        return ResponseEntity.ok(gkFrontApiService.buildSearchDiscovery());
    }

    @GetMapping("/search/results/")
    public ResponseEntity<?> searchResults(@RequestParam(value = "q", required = false) String keyword)
    {
        return ResponseEntity.ok(gkFrontApiService.buildSearchResults(keyword));
    }

    @GetMapping("/footer/qr/")
    public ResponseEntity<?> footerQr()
    {
        return ResponseEntity.ok(gkFrontApiService.buildFooterQrConfig());
    }

    @PostMapping("/rank/messages/")
    public ResponseEntity<?> submitRankMessage(@RequestBody(required = false) Map<String, Object> payload)
    {
        return ResponseEntity.ok(gkFrontApiService.submitRankMessage(payload));
    }
}
