package com.guang.documentmaker.agent.graph.nodes;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.guang.documentmaker.agent.context.StreamHandlerContext;
import com.guang.documentmaker.constant.PromptConstant;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.ArticleStyleEnum;
import com.guang.documentmaker.model.enmus.SseMessageTypeEnum;
import com.guang.documentmaker.utils.GsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.function.Consumer;

import static com.guang.documentmaker.agent.utils.StylePromptUtil.getStylePrompt;

/**
 * @Author L.
 * @Date 2026/5/14 11:13
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Component
public class ContentGeneratorAgent implements NodeAction {
    @Resource
    private DashScopeChatModel dashScopeChatModel;


    public static final String INPUT_MAIN_TITLE = "mainTitle";
    public static final String INPUT_SUB_TITLE = "subTitle";
    public static final String INPUT_OUTLINE = "outline";
    public static final String INPUT_STYLE = "style";
    public static final String OUTPUT_CONTENT = "content";

    @Override
    public Map<String, Object> apply(OverAllState state) throws Exception {
        String mainTitle = state.value(INPUT_MAIN_TITLE)
                .map(Object::toString)
                .orElseThrow(() -> new IllegalArgumentException("缺少主标题参数"));

        String subTitle = state.value(INPUT_SUB_TITLE)
                .map(Object::toString)
                .orElse("");
        @SuppressWarnings("unchecked")
        ArticleState.OutlineResult outline = state.value(INPUT_OUTLINE)
                .map(v -> {
                    if (v instanceof ArticleState.OutlineResult) {
                        return (ArticleState.OutlineResult) v;
                    }
                    return GsonUtils.fromJson(GsonUtils.toJson(v), ArticleState.OutlineResult.class);
                })
                .orElseThrow(() -> new IllegalArgumentException("缺少大纲参数"));
        String style = state.value(INPUT_STYLE)
                .map(Object::toString)
                .orElse(null);
        log.info("ContentGeneratorAgent 开始执行: mainTitle={}", mainTitle);

        // prompt
        String outlineText = GsonUtils.toJson(outline);
        String prompt = PromptConstant.AGENT3_CONTENT_PROMPT
                .replace("{mainTitle}", mainTitle)
                .replace("{subTitle}", subTitle)
                .replace("{outline}", outlineText)
                + getStylePrompt(style);
        Consumer<String> streamHandler = StreamHandlerContext.get();
        String content = callWithStreaming(prompt, streamHandler);
        log.info("ContentGeneratorAgent 执行完成: 正文长度={}", content.length());

        return Map.of(OUTPUT_CONTENT, content);
    }

    private String callWithStreaming(String prompt, Consumer<String> streamHandler) {
        StringBuilder contentBuilder = new StringBuilder();
        Flux<ChatResponse> streamResponse = dashScopeChatModel.stream(new Prompt(new UserMessage(prompt)));
        streamResponse.doOnNext((response) -> {
                    String chunk = response.getResult().getOutput().getText();
                    if (chunk != null && !chunk.isEmpty()) {
                        contentBuilder.append(chunk);
                        streamHandler.accept(SseMessageTypeEnum.AGENT2_STREAMING.getStreamingPrefix() + chunk);

                    }
                })
                .doOnError(error -> log.error("OutlineGeneratorAgent 流式调用失败", error))
                .blockLast();
        return contentBuilder.toString();
    }


}
