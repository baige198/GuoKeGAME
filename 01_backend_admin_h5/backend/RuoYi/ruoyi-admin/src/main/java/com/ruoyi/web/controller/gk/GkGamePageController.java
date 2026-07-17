package com.ruoyi.web.controller.gk;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class GkGamePageController
{
    @GetMapping("/game")
    public String gamePage()
    {
        return "redirect:/game/index.html?v=20260422#/home";
    }
}
