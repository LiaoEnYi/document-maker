package com.guang.documentmaker.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @Author L.
 * @Date 2026/5/1 13:54
 * @Description TODO
 * @Version 1.0
 */
@RestController
public class HealthController {

    @GetMapping("/health")
    public String health() {
        return "hello spring boot";
    }
}
