package com.ruoyi.web.controller.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/client/releases")
public class ApiClientController extends ApiBaseController
{
    @Autowired
    private IGkFrontApiService gkFrontApiService;

    @GetMapping("/latest/")
    public ResponseEntity<?> latestRelease(@RequestParam(value = "platform", required = false) String platform,
        @RequestParam(value = "channel", required = false) String channel)
    {
        return ResponseEntity.ok(gkFrontApiService.buildLatestClientRelease(platform, channel));
    }

    @GetMapping("/download-hub/")
    public ResponseEntity<?> downloadHub()
    {
        return ResponseEntity.ok(gkFrontApiService.buildDownloadHubData());
    }
}
