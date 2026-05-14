package com.guang.documentmaker.agent.graph.nodes;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.google.gson.reflect.TypeToken;
import com.guang.documentmaker.constant.PromptConstant;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.ArticleStyleEnum;
import com.guang.documentmaker.utils.GsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.guang.documentmaker.agent.utils.StylePromptUtil.getStylePrompt;

/**
 * @Author L.
 * @Date 2026/5/14 10:37
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Component
public class TitleGeneratorAgent implements NodeAction {
    @Resource
    private DashScopeChatModel dashScopeChatModel;

    public static final String INPUT_TOPIC = "topic";
    public static final String INPUT_STYLE = "style";
    public static final String OUTPUT_TITLE_OPTIONS = "titleOptions";

    @Override
    public Map<String, Object> apply(OverAllState state) throws Exception {
        String topic = state.value(INPUT_TOPIC)
                .map(Object::toString)
                .orElseThrow(() -> new IllegalArgumentException("缺少选题参数"));

        String style = state.value(INPUT_STYLE)
                .map(Object::toString)
                .orElse(null);
        log.info("TitleGeneratorAgent 开始执行: topic={}, style={}", topic, style);

        String prompt = PromptConstant.AGENT1_TITLE_PROMPT
                .replace("{topic}", topic)
                + getStylePrompt(style);
        ChatResponse response = dashScopeChatModel.call(new Prompt(new UserMessage(prompt)));
        String content = response.getResult().getOutput().getText();
        List<ArticleState.TitleOption> titleOptions = GsonUtils.fromJson(content, new TypeToken<List<ArticleState.TitleOption>>() {
        });

        log.info("TitleGeneratorAgent 执行完成: 生成了 {} 个标题方案", titleOptions.size());

        return Map.of(OUTPUT_TITLE_OPTIONS, titleOptions);
    }

}
