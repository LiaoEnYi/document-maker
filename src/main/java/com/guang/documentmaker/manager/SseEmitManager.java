package com.guang.documentmaker.manager;

import com.guang.documentmaker.constant.ArticleConstant;
import com.guang.documentmaker.model.entity.Article;
import com.mybatisflex.annotation.Table;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @Author L.
 * @Date 2026/5/6 16:28
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Component
public class SseEmitManager {
    private final Map<String, SseEmitter> map = new ConcurrentHashMap<>();

    /**
     * 创建SseEmitter （带超时时间）
     * @param taskId 任务ID
     * @return SseEmitter
     */
    public SseEmitter createEmitter(String taskId) {
        SseEmitter sseEmitter = new SseEmitter(ArticleConstant.SSE_TIMEOUT_MS);
        sseEmitter.onTimeout(() -> {
            log.warn("SSE 连接超时, taskId={}", taskId);
            map.remove(taskId);
        });
        sseEmitter.onCompletion(() -> {
            log.info("SSE 连接完成, taskId={}", taskId);
            map.remove(taskId);
        });
        sseEmitter.onError((e) -> {
            log.error("SSE 连接错误, taskId={}", taskId, e);
            map.remove(taskId);
        });
        map.put(taskId, sseEmitter);
        log.info("SSE 连接已创建, taskId={}", taskId);
        return sseEmitter;
    }

    /**
     * 发送消息
     * @param taskId 任务ID
     * @param message 消息内容
     */
    public void send(String taskId, String message) {
        SseEmitter sseEmitter = map.get(taskId);
        if (sseEmitter == null) {
            log.warn("SSE Emitter 不存在, taskId={}", taskId);
            return;
        }
        try {
            sseEmitter.send(SseEmitter.event()
                    .data(message)
                    .reconnectTime(ArticleConstant.SSE_RECONNECT_TIME_MS));
            log.debug("SSE 消息发送成功, taskId={}, message={}", taskId, message);
        } catch (IOException e) {
            log.error("SSE 消息发送失败, taskId={}", taskId, e);
            map.remove(taskId);
        }
    }

    /**
     * 完成连接
     *
     * @param taskId 任务ID
     */
    public void complete(String taskId) {
        SseEmitter sseEmitter = map.get(taskId);
        if (sseEmitter == null) {
            log.warn("SSE Emitter 不存在, taskId={}", taskId);
            return;
        }
        try {
            sseEmitter.complete();
            log.info("SSE 连接已完成, taskId={}", taskId);
        } catch (Exception e) {
            log.error("SSE 连接完成失败, taskId={}", taskId, e);
        } finally {
            map.remove(taskId);
        }
    }

    /**
     * 检查 Emitter 是否存在
     *
     * @param taskId 任务ID
     * @return 是否存在
     */
    public boolean exists(String taskId) {
        return map.containsKey(taskId);
    }
}
