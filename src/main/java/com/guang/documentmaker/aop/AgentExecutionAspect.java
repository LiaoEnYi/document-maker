package com.guang.documentmaker.aop;

import com.guang.documentmaker.annotation.AgentExecute;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.entity.AgentLog;
import com.guang.documentmaker.service.AgentLogService;
import com.guang.documentmaker.utils.GsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.checkerframework.checker.units.qual.N;
import org.springframework.objenesis.instantiator.gcj.GCJInstantiator;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/12 11:44
 * @Description 智能体执行 AOP 切面
 * @Version 1.0
 */
@Slf4j
@Aspect
@Component
public class AgentExecutionAspect {

    @Resource
    private AgentLogService agentLogService;

    @Around("@annotation(agentExecute)")
    public Object aroundAgentExecution(ProceedingJoinPoint pjp, AgentExecute agentExecute) throws Throwable {
        long startTime = System.currentTimeMillis();
        LocalDateTime startDateTime = LocalDateTime.now();
        String taskId = extractTaskId(pjp);
        String inputData = extractInputData(pjp);
        String prompt = extractPrompt(pjp);

        AgentLog agentLog = AgentLog.builder()
                .taskId(taskId)
                .agentName(agentExecute.value())
                .startTime(startDateTime)
                .status("RUNNING")
                .prompt(prompt)
                .inputData(inputData)
                .build();
        Object result = null;
        try {
            result = pjp.proceed();
            agentLog.setStatus("SUCCESS");
            agentLog.setEndTime(LocalDateTime.now());
            agentLog.setDurationMs((int) (System.currentTimeMillis() - startTime));
            agentLog.setOutputData(extractOutputData(result));

            log.info("智能体执行成功: {}, taskId={}, 耗时={}ms",
                    agentExecute.value(), taskId, agentLog.getDurationMs());

        } catch (Throwable e) {
            // 记录失败状态
            agentLog.setStatus("FAILED");
            agentLog.setEndTime(LocalDateTime.now());
            agentLog.setDurationMs((int) (System.currentTimeMillis() - startTime));
            agentLog.setErrorMessage(e.getMessage() != null ? e.getMessage() : e.getClass().getName());

            log.error("智能体执行失败: {}, taskId={}, 错误={}",
                    agentExecute.value(), taskId, e.getMessage(), e);

            throw e;
        } finally {
            agentLogService.saveLogAsync(agentLog);
        }
        return result;
    }

    private String extractOutputData(Object result) {
        try {
            if (result == null) {
                return null;
            }
            if (result instanceof String || result instanceof Number || result instanceof Boolean) {
                return String.valueOf(result);
            }
            if (result instanceof List) {
                return "{\"listSize\":" + ((List<?>) result).size() + "}";
            }
            return "{\"type\": \"" + result.getClass().getSimpleName() + "\"}";
        } catch (Exception e) {
            log.warn("提取输出数据失败", e);
            return null;
        }

    }


    private String extractPrompt(ProceedingJoinPoint pjp) {
        try {

            MethodSignature signature = (MethodSignature) pjp.getSignature();
            Method method = signature.getMethod();
            return method.getDeclaringClass().getSimpleName() + "." + method.getName();
        } catch (Exception e) {
            return null;
        }
    }

    private String extractInputData(ProceedingJoinPoint pjp) {
        try {
            Object[] args = pjp.getArgs();
            if (args == null || args.length == 0) {
                return null;
            }
            HashMap<String, Object> inputMap = new HashMap<>();
            MethodSignature signature = (MethodSignature) pjp.getSignature();
            String[] paramNames = signature.getParameterNames();
            for (int i = 0; i < args.length && i < paramNames.length; i++) {
                Object arg = args[i];
                if (arg instanceof String || arg instanceof Number || arg instanceof Boolean) {
                    inputMap.put(paramNames[i], arg);
                } else if (arg instanceof ArticleState) {
                    ArticleState state = (ArticleState) arg;
                    inputMap.put("taskId", state.getTaskId());
                    if (state.getTitle() != null) {
                        inputMap.put("mainTitle", state.getTitle().getMainTitle());
                    }
                }
            }
            return inputMap.isEmpty() ? null : GsonUtils.toJson(inputMap);
        } catch (Exception e) {
            log.warn("提取数据失败", e);
            return null;
        }
    }

    private String extractTaskId(ProceedingJoinPoint pjp) {
        Object[] args = pjp.getArgs();
        if (args == null || args.length == 0) {
            return "unknown";
        }
        for (Object arg : args) {
            if (arg instanceof ArticleState) {
                return ((ArticleState) arg).getTaskId();
            }
        }
        for (Object arg : args) {
            if (arg instanceof String) {
                return (String) arg;
            }
        }
        return "unknown";
    }

}
