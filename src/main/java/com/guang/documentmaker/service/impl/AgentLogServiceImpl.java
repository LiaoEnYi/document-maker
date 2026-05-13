package com.guang.documentmaker.service.impl;

import com.guang.documentmaker.mapper.AgentLogMapper;
import com.guang.documentmaker.model.entity.AgentLog;
import com.guang.documentmaker.model.vo.AgentExecutionStats;
import com.guang.documentmaker.service.AgentLogService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/12 11:47
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Service
public class AgentLogServiceImpl extends ServiceImpl<AgentLogMapper, AgentLog> implements AgentLogService {

    @Override
    @Async
    public void saveLogAsync(AgentLog agentLog) {
        try {
            this.save(agentLog);
            log.info("智能体日志已保存, taskId={}, agentName={}, status={}, durationMs={}",
                    agentLog.getTaskId(), agentLog.getAgentName(), agentLog.getStatus(), agentLog.getDurationMs());
        } catch (Exception e) {
            log.error("保存智能体日志失败, taskId={}, agentName={}",
                    agentLog.getTaskId(), agentLog.getAgentName(), e);
        }
    }

    @Override
    public List<AgentLog> getLogsByTaskId(String taskId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("taskId", taskId)
                .orderBy("createTime", false);
        return this.list(queryWrapper);
    }

    @Override
    public AgentExecutionStats getExecutionStats(String taskId) {
        List<AgentLog> logs = getLogsByTaskId(taskId);
        if (logs == null || logs.isEmpty()) {
            return AgentExecutionStats.builder()
                    .taskId(taskId)
                    .agentCount(0)
                    .totalDurationMs(0)
                    .overallStatus("NOT_FOUND")
                    .build();
        }
        int totalDurationMs = 0;
        HashMap<String, Integer> agentDurations = new HashMap<>();
        String overallStatus = "SUCCESS";
        for (AgentLog log : logs) {
            if (log.getDurationMs() != null) {
                totalDurationMs += log.getDurationMs();
                agentDurations.put(log.getAgentName(), log.getDurationMs());
            }
            if ("FAILED".equals(log.getStatus())) {
                overallStatus = "FAILED";
            } else if ("RUNNING".equals(log.getStatus()) && !"FAILED".equals(overallStatus)) {
                overallStatus = "RUNNING";
            }
        }
        return AgentExecutionStats.builder()
                .taskId(taskId)
                .totalDurationMs(totalDurationMs)
                .agentCount(logs.size())
                .agentDurations(agentDurations)
                .overallStatus(overallStatus)
                .logs(logs)
                .build();
    }
}
