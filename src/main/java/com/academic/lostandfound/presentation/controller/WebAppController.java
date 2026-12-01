package com.academic.lostandfound.presentation.controller;

import java.util.Map;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/** Serves the Expo SPA and API from one origin in the hosted demo. */
@Controller
@Profile("cloud-demo")
public class WebAppController {
    @GetMapping({"/", "/login", "/register", "/lookup", "/publish", "/detail", "/profile",
            "/contact", "/inbox", "/edit-profile", "/edit-item", "/settings", "/legal"})
    public String app() {
        return "forward:/index.html";
    }

    @GetMapping("/healthz")
    @ResponseBody
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
