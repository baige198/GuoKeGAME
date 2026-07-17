package com.ruoyi.web.controller.api;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.service.front.IGkFrontAuthService;

@Anonymous
public abstract class ApiBaseController
{
    @Autowired
    protected IGkFrontAuthService gkFrontAuthService;

    protected SysUser getCurrentUser(HttpServletRequest request)
    {
        return gkFrontAuthService.resolveUserByToken(request.getHeader("Authorization"), request);
    }

    protected ResponseEntity<Map<String, Object>> unauthorized()
    {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("detail", "Authentication required.");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(body);
    }

    protected ResponseEntity<Map<String, Object>> badRequest(String detail)
    {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("detail", detail);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
