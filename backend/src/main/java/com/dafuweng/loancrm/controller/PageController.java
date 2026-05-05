package com.dafuweng.loancrm.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {
    @GetMapping("/")
    public String root() {
        return "redirect:/pc/";
    }

    @GetMapping("/pc")
    public String pc() {
        return "redirect:/pc/";
    }

    @GetMapping("/pc/")
    public String pcIndex() {
        return "forward:/pc/index.html";
    }

    @GetMapping("/mobile")
    public String mobile() {
        return "redirect:/mobile/";
    }

    @GetMapping("/mobile/")
    public String mobileIndex() {
        return "forward:/mobile/index.html";
    }
}
