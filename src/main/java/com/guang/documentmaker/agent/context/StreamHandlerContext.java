package com.guang.documentmaker.agent.context;

import org.stringtemplate.v4.ST;

import java.util.function.Consumer;

/**
 * @Author L.
 * @Date 2026/5/14 10:29
 * @Description TODO
 * @Version 1.0
 */
public class StreamHandlerContext {
    private static final ThreadLocal<Consumer<String>> STREAM_HANDLER = new ThreadLocal<>();

    public static void set(Consumer<String> handler) {
        STREAM_HANDLER.set(handler);
    }

    public static Consumer<String> get() {
        return STREAM_HANDLER.get();
    }

    public static void clear() {
        STREAM_HANDLER.remove();
    }

    public static void send(String message) {
        Consumer<String> handler = STREAM_HANDLER.get();
        if (handler != null && message != null) {
            handler.accept(message);
        }
    }
}
