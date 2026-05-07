package com.guang.documentmaker.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * @Author L.
 * @Date 2026/5/7 12:27
 * @Description TODO
 * @Version 1.0
 */
@Data
@ConfigurationProperties(prefix = "nano-banana")
@Configuration
public class NanoBananaConfig {
    private String apiKey;
    private String model;
    private String aspectRatio = "16:9";
    private String imageSize = "1K";
    private String outputMineType = "image/png";
}
