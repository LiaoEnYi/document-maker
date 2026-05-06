package com.guang.documentmaker.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * @Author L.
 * @Date 2026/5/6 15:54
 * @Description pexels配置
 * @Version 1.0
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "pexels")
public class PexelsConfig {
    private String apiKey;
}
