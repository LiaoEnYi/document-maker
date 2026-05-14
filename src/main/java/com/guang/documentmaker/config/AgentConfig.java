package com.guang.documentmaker.config;

import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @Author L.
 * @Date 2026/5/14 10:23
 * @Description TODO
 * @Version 1.0
 */
@Getter
@Configuration
public class AgentConfig {

    @Value("${article.agent.orchestrator.enabled}")
    private boolean orchestratorEnabled;

    @Value("${article.agent.max-iterations}")
    private int maxIterations;

    /**
     * 提供内存状态保存器（单例）
     * @return MemorySaver
     */
    @Bean
    public MemorySaver memorySaver() {
        return new MemorySaver();
    }
}
