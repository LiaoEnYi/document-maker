package com.guang.documentmaker.chatmodel;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;

import org.springframework.boot.test.context.SpringBootTest;

/**
 * @Author L.
 * @Date 2026/5/6 18:13
 * @Description TODO
 * @Version 1.0
 */
@SpringBootTest
public class DashscopeChatModelTest {
    @Resource
    private DashScopeChatModel chatModel;

    @Test
    void chatModelTest() {
        String content = chatModel.call("你是什么模型");
        System.out.println("content = " + content);
    }
}
