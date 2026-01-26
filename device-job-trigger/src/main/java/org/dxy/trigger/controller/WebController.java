package org.dxy.trigger.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * @description Web页面控制器
 * @author dxy
 * @createTime 2026/1/26 22:30
 */
@Controller
public class WebController {

    @GetMapping("/")
    public String index() {
        return "forward:/index.html";
    }
    
    @GetMapping("/test")
    public String test() {
        return "forward:/index.html";
    }
}