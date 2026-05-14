package com.guang.documentmaker.agent.graph;

import com.alibaba.cloud.ai.graph.*;
import com.alibaba.cloud.ai.graph.action.AsyncNodeAction;
import com.guang.documentmaker.agent.context.StreamHandlerContext;
import com.guang.documentmaker.agent.graph.nodes.*;
import com.guang.documentmaker.agent.parallel.ParallelImageGenerator;
import com.guang.documentmaker.config.AgentConfig;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.SseMessageTypeEnum;
import com.guang.documentmaker.model.entity.Article;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static com.alibaba.cloud.ai.graph.StateGraph.END;
import static com.alibaba.cloud.ai.graph.StateGraph.START;
import static com.alibaba.cloud.ai.graph.action.AsyncNodeAction.node_async;

/**
 * @Author L.
 * @Date 2026/5/14 19:34
 * @Description 使用 Spring Ai Alibaba 的 StateGraph 编辑图
 * @Version 1.0
 */
@Slf4j
@Service
public class ArticleAgentGraph {
    @Resource
    private AgentConfig agentConfig;
    // region 节点
    @Resource
    private TitleGeneratorAgent titleGeneratorAgent;
    @Resource
    private OutlineGeneratorAgent outlineGeneratorAgent;
    @Resource
    private ContentGeneratorAgent contentGeneratorAgent;
    @Resource
    private ImageAnalyzerAgent imageAnalyzerAgent;
    @Resource
    private ParallelImageGenerator parallelImageGenerator;
    @Resource
    private ContentMergeAgent contentMergeAgent;
    // endregion
    // region 状态键常量
    private static final String KEY_TASK_ID = "taskId";
    private static final String KEY_TOPIC = "topic";
    private static final String KEY_STYLE = "style";
    private static final String KEY_USER_DESCRIPTION = "userDescription";
    private static final String KEY_MAIN_TITLE = "mainTitle";
    private static final String KEY_SUB_TITLE = "subTitle";
    private static final String KEY_TITLE_OPTIONS = "titleOptions";
    private static final String KEY_OUTLINE = "outline";
    private static final String KEY_CONTENT = "content";
    private static final String KEY_CONTENT_WITH_PLACEHOLDERS = "contentWithPlaceholders";
    private static final String KEY_IMAGE_REQUIREMENTS = "imageRequirements";
    private static final String KEY_IMAGES = "images";
    private static final String KEY_FULL_CONTENT = "fullContent";
    private static final String KEY_ENABLED_IMAGE_METHODS = "enabledImageMethods";

    // endregion

    /**
     * 阶段一：生成标题方案
     * @param state 流转于节点间的状态字
     * @param streamHandler 流式处理器
     */
    public void executePhase1_GenerateTitles(ArticleState state, Consumer<String> streamHandler) {
        log.info("阶段1（多智能体编排）：开始生成标题，taskId={}", state.getTaskId());
        try {
            Map<String, Object> inputs = new HashMap<>();
            inputs.put(KEY_TASK_ID, state.getTaskId());
            inputs.put(KEY_TOPIC, state.getTopic());
            inputs.put(KEY_STYLE, state.getStyle());
            // 构建图
            KeyStrategyFactory keyStrategyFactory = createKeyStrategyFactory();
            CompiledGraph graph = new StateGraph(keyStrategyFactory)
                    .addNode("titleGenerator", node_async(titleGeneratorAgent))
                    .addEdge(START, "titleGenerator")
                    .addEdge("titleGenerator", END)
                    .compile();
            Optional<OverAllState> result = graph.invoke(inputs);
            if (result.isPresent()) {
                OverAllState finalState = result.get();
                @SuppressWarnings("unchecked")
                List<ArticleState.TitleOption> titleOptions = finalState.value(KEY_TITLE_OPTIONS)
                        .map(v -> (List<ArticleState.TitleOption>) v)
                        .orElse(null);
                if (titleOptions != null) {
                    state.setTitleOptions(titleOptions);
                    streamHandler.accept(SseMessageTypeEnum.AGENT1_COMPLETE.getValue());
                    log.info("阶段1（多智能体编排）：标题方案生成完成，数量={}", titleOptions.size());
                } else {
                    throw new RuntimeException("标题方案生成失败");
                }
            } else {
                throw new RuntimeException("标题方案生成失败");
            }
        } catch (Exception e) {
            log.error("阶段1：标题方案生成失败, taskId={}", state.getTaskId(), e);
            throw new RuntimeException("标题方案生成失败:" + e.getMessage(), e);
        }
    }

    public void executePhase2_GenerateOutline(ArticleState state, Consumer<String> streamHandler) {
        log.info("阶段2（多智能体编排）：开始生成大纲, taskId={}", state.getTaskId());
        StreamHandlerContext.set(streamHandler);
        try {
            Map<String, Object> inputs = new HashMap<>();
            inputs.put(KEY_TASK_ID, state.getTaskId());
            inputs.put(KEY_MAIN_TITLE, state.getTitle().getMainTitle());
            inputs.put(KEY_SUB_TITLE, state.getTitle().getSubTitle());
            inputs.put(KEY_USER_DESCRIPTION, state.getUserDescription());
            inputs.put(KEY_STYLE, state.getStyle());

            KeyStrategyFactory keyStrategyFactory = createKeyStrategyFactory();
            CompiledGraph graph = new StateGraph(keyStrategyFactory)
                    .addNode("outlineGenerator", node_async(outlineGeneratorAgent))
                    .addEdge(START, "outlineGenerator")
                    .addEdge("outlineGenerator", END)
                    .compile();
            Optional<OverAllState> result = graph.invoke(inputs);
            if (result.isPresent()) {
                OverAllState finalState = result.get();
                ArticleState.OutlineResult outline = finalState.value(KEY_OUTLINE)
                        .map(v -> {
                            if (v instanceof ArticleState.OutlineResult) {
                                return (ArticleState.OutlineResult) v;
                            }
                            return null;
                        })
                        .orElse(null);
                if (outline != null) {
                    state.setOutline(outline);
                    streamHandler.accept(SseMessageTypeEnum.AGENT2_COMPLETE.getValue());
                    log.info("阶段2（多智能体编排）：大纲生成完成, 章节数={}", outline.getSections().size());
                } else {
                    throw new RuntimeException("大纲生成失败");
                }
            } else {
                throw new RuntimeException("大纲生成失败");
            }
        } catch (Exception e) {
            log.error("阶段2：大纲生成失败, taskId={}", state.getTaskId(), e);
            throw new RuntimeException("大纲生成失败:" + e.getMessage(), e);
        } finally {
            StreamHandlerContext.clear();
        }
    }

    public void executePhase3_GenerateContent(ArticleState state, Consumer<String> streamHandler) {
        log.info("阶段3（多智能体编排）：开始生成正文+配图, taskId={}", state.getTaskId());
        StreamHandlerContext.set(streamHandler);

        try {
            Map<String, Object> inputs = new HashMap<>();
            inputs.put(KEY_TASK_ID, state.getTaskId());
            inputs.put(KEY_MAIN_TITLE, state.getTitle().getMainTitle());
            inputs.put(KEY_SUB_TITLE, state.getTitle().getSubTitle());
            inputs.put(KEY_OUTLINE, state.getOutline());
            inputs.put(KEY_STYLE, state.getStyle());
            inputs.put(KEY_ENABLED_IMAGE_METHODS, state.getEnabledImageMethods());
            CompiledGraph graph = new StateGraph(createKeyStrategyFactory())
                    .addNode("contentGenerator", node_async(contentGeneratorAgent))
                    .addNode("imageAnalyzer", node_async(imageAnalyzerAgent))
                    .addNode("parallelImageGenerator", node_async(parallelImageGenerator))
                    .addNode("contentMerge", node_async(contentMergeAgent))
                    .addEdge(START, "contentGenerator")
                    .addEdge("contentGenerator", "imageAnalyzer")
                    .addEdge("imageAnalyzer", "parallelImageGenerator")
                    .addEdge("parallelImageGenerator", "contentMerge")
                    .addEdge("contentMerge", END)
                    .compile();
            Optional<OverAllState> result = graph.invoke(inputs);
            if (result.isPresent()) {
                OverAllState finalState = result.get();
                String contentWithPlaceholders = finalState.value(KEY_CONTENT_WITH_PLACEHOLDERS)
                        .map(Object::toString)
                        .orElse(null);
                String content = finalState.value(KEY_CONTENT)
                        .map(Object::toString)
                        .orElse(null);
                @SuppressWarnings("unchecked")
                List<ArticleState.ImageRequirement> imageRequirements = finalState.value(KEY_IMAGE_REQUIREMENTS)
                        .map(v -> (List<ArticleState.ImageRequirement>) v)
                        .orElse(null);

                @SuppressWarnings("unchecked")
                List<ArticleState.ImageResult> images = finalState.value(KEY_IMAGES)
                        .map(v -> (List<ArticleState.ImageResult>) v)
                        .orElse(null);

                String fullContent = finalState.value(KEY_FULL_CONTENT)
                        .map(Object::toString)
                        .orElse(null);
                if (contentWithPlaceholders != null) {
                    state.setContent(contentWithPlaceholders);
                } else if (content != null) {
                    state.setContent(content);
                }
                streamHandler.accept(SseMessageTypeEnum.AGENT3_COMPLETE.getValue());
                if (imageRequirements != null) {
                    state.setImageRequirements(imageRequirements);
                    streamHandler.accept(SseMessageTypeEnum.AGENT4_COMPLETE.getValue());
                }
                if (images != null) {
                    state.setImages(images);
                    streamHandler.accept(SseMessageTypeEnum.AGENT5_COMPLETE.getValue());
                }
                if (fullContent != null) {
                    state.setFullContent(fullContent);
                    streamHandler.accept(SseMessageTypeEnum.MERGE_COMPLETE.getValue());
                }
                log.info("阶段3（多智能体编排）：正文+配图生成完成, 正文长度={}, 图片数={}",
                        contentWithPlaceholders != null ? contentWithPlaceholders.length() : 0,
                        images != null ? images.size() : 0);
            } else {
                throw new RuntimeException("正文+配图生成失败");
            }

        } catch (Exception e) {
            log.error("阶段3：正文+配图生成失败, taskId={}", state.getTaskId(), e);
            throw new RuntimeException("正文+配图生成失败:" + e.getMessage(), e);
        } finally {
            StreamHandlerContext.clear();
        }
    }

    private KeyStrategyFactory createKeyStrategyFactory() {
        return () -> {
            HashMap<String, KeyStrategy> strategies = new HashMap<>();
            strategies.put(KEY_TASK_ID, KeyStrategy.REPLACE);
            strategies.put(KEY_TOPIC, KeyStrategy.REPLACE);
            strategies.put(KEY_STYLE, KeyStrategy.REPLACE);
            strategies.put(KEY_USER_DESCRIPTION, KeyStrategy.REPLACE);
            strategies.put(KEY_MAIN_TITLE, KeyStrategy.REPLACE);
            strategies.put(KEY_SUB_TITLE, KeyStrategy.REPLACE);
            strategies.put(KEY_TITLE_OPTIONS, KeyStrategy.REPLACE);
            strategies.put(KEY_OUTLINE, KeyStrategy.REPLACE);
            strategies.put(KEY_CONTENT, KeyStrategy.REPLACE);
            strategies.put(KEY_CONTENT_WITH_PLACEHOLDERS, KeyStrategy.REPLACE);
            strategies.put(KEY_IMAGE_REQUIREMENTS, KeyStrategy.REPLACE);
            strategies.put(KEY_IMAGES, KeyStrategy.REPLACE);
            strategies.put(KEY_FULL_CONTENT, KeyStrategy.REPLACE);
            strategies.put(KEY_ENABLED_IMAGE_METHODS, KeyStrategy.REPLACE);
            return strategies;
        };
    }
}
