package com.guang.documentmaker.service;

import com.guang.documentmaker.model.entity.AgentLog;
import com.guang.documentmaker.model.vo.AgentExecutionStats;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/12 11:47
 * @Description TODO
 * @Version 1.0
 */
public interface AgentLogService extends IService<AgentLog> {
    void saveLogAsync(AgentLog agentLog);

    List<AgentLog> getLogsByTaskId(String taskId);

    AgentExecutionStats getExecutionStats(String taskId);
}
