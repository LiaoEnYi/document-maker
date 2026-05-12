package com.guang.documentmaker.config;

import com.stripe.Stripe;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * @Author L.
 * @Date 2026/5/12 9:46
 * @Description TODO
 * @Version 1.0
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "stripe")
public class StripeConfig {
    private String apiKey;
    private String webhookSecret;
    private String successUrl;
    private String cancelUrl;

    @PostConstruct
    public void init() {
        Stripe.apiKey = this.apiKey;
    }
}
