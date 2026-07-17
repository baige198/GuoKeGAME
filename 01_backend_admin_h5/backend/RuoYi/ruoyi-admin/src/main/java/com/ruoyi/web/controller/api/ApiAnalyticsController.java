package com.ruoyi.web.controller.api;

import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.utils.IpUtils;
import com.ruoyi.system.service.front.IGkFrontApiService;

@Anonymous
@RestController
@CrossOrigin(origins = "*")
@RequestMapping("/api/analytics")
public class ApiAnalyticsController
{
    @Autowired
    private IGkFrontApiService gkFrontApiService;

    @PostMapping("/visit/")
    public ResponseEntity<?> visit(@RequestBody(required = false) Map<String, Object> payload, HttpServletRequest request)
    {
        String userAgent = request == null ? "" : request.getHeader("User-Agent");
        String ipaddr = request == null ? "" : IpUtils.getIpAddr(request);
        return ResponseEntity.ok(gkFrontApiService.recordVisit(payload, ipaddr, userAgent));
    }
}
