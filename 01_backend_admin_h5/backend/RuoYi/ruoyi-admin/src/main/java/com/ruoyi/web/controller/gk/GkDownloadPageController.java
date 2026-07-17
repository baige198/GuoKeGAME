package com.ruoyi.web.controller.gk;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class GkDownloadPageController
{
    @GetMapping("/download")
    public String downloadPage()
    {
        return "redirect:/download/index.html?v=20260422";
    }
}
