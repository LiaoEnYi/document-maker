package com.guang.documentmaker.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * @Author L.
 * @Date 2026/5/7 12:38
 * @Description TODO
 * @Version 1.0
 */
@Data
@ConfigurationProperties(prefix = "mermaid")
@Configuration
public class MermaidConfig {
    private String cliCommand = "mmd";
    private String backgroundColor = "transparent";
    private String outputFormat = "svg";
    private Integer width = 1200;
    private Long timeout = 30000L;
}
