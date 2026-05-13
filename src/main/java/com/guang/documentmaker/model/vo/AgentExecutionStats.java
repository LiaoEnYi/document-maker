package com.guang.documentmaker.model.vo;

import com.guang.documentmaker.model.entity.AgentLog;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * @Author L.
 * @Date 2026/5/12 11:38
 * @Description TODO
 * @Version 1.0
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AgentExecutionStats implements Serializable {
    private String taskId;
    private Integer totalDurationMs;
    private Integer agentCount;
    private Map<String, Integer> agentDurations;
    private String overallStatus;
    private List<AgentLog> logs;
}
