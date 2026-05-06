package com.guang.documentmaker.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import com.guang.documentmaker.constant.PromptConstant;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.ImageMethodEnum;
import com.guang.documentmaker.model.enmus.SseMessageTypeEnum;
import com.guang.documentmaker.utils.GsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * @Author L.
 * @Date 2026/5/6 14:16
 * @Description 文章生成
 * @Version 1.0
 */
@Slf4j
@Service
public class ArticleAgentService {
    @Resource
    private DashScopeChatModel dashScopeChatModel;

    @Resource
    private ImageSearchService imageSearchService;

    /**
     * 完整的文章生成流程
     * @param state AgentState
     * @param streamHandler 流式返回处理器
     */
    public void executeArticleGeneration(ArticleState state, Consumer<String> streamHandler) {
        try {
            // 智能体1：生成标题
            log.info("智能体1：开始生成标题, taskId={}", state.getTaskId());
            agent1GenerateTitle(state);
            streamHandler.accept(SseMessageTypeEnum.AGENT1_COMPLETE.getValue());

            // 智能体2：生成大纲（流式输出）
            log.info("智能体2：开始生成大纲, taskId={}", state.getTaskId());
            agent2GenerateOutline(state, streamHandler);
            streamHandler.accept(SseMessageTypeEnum.AGENT2_COMPLETE.getValue());

            // 智能体3：生成正文（流式输出）
            log.info("智能体3：开始生成正文, taskId={}", state.getTaskId());
            agent3GenerateContent(state, streamHandler);
            streamHandler.accept(SseMessageTypeEnum.AGENT3_COMPLETE.getValue());

            // 智能体4：分析配图需求
            log.info("智能体4：开始分析配图需求, taskId={}", state.getTaskId());
            agent4AnalyzeImageRequirements(state);
            streamHandler.accept(SseMessageTypeEnum.AGENT4_COMPLETE.getValue());

            // 智能体5：生成配图
            log.info("智能体5：开始生成配图, taskId={}", state.getTaskId());
            agent5GenerateImages(state, streamHandler);
            streamHandler.accept(SseMessageTypeEnum.AGENT5_COMPLETE.getValue());

            // 图文合成：将配图插入正文
            log.info("开始图文合成, taskId={}", state.getTaskId());
            mergeImagesIntoContent(state);
            streamHandler.accept(SseMessageTypeEnum.MERGE_COMPLETE.getValue());

            log.info("文章生成完成, taskId={}", state.getTaskId());
        } catch (Exception e) {
            log.error("文章生成失败, taskId={}", state.getTaskId(), e);
            throw new RuntimeException("文章生成失败: " + e.getMessage(), e);
        }
    }

    /**
     * agent 1 生成标题
     * @param state AgentState
     */
    private void agent1GenerateTitle(ArticleState state) {
        String prompt = PromptConstant.AGENT1_TITLE_PROMPT
                .replace("{topic}", state.getTopic());
        String content = callLlm(prompt);
        ArticleState.TitleResult titleResult = parseJsonResponse(content, ArticleState.TitleResult.class, "标题");
        state.setTitle(titleResult);
        log.info("智能体1：标题生成成功, mainTitle={}", titleResult.getMainTitle());
    }

    /**
     * agent 2 生成大纲
     * @param state AgentState
     * @param streamHandler 流式处理器
     */
    private void agent2GenerateOutline(ArticleState state, Consumer<String> streamHandler) {

           String prompt = PromptConstant.AGENT2_OUTLINE_PROMPT
                .replace("{mainTitle}", state.getTitle().getMainTitle())
                .replace("{subTitle}", state.getTitle().getSubTitle());
        String content = callLlmWithStreaming(prompt, streamHandler, SseMessageTypeEnum.AGENT2_STREAMING);
        ArticleState.OutlineResult outlineResult = parseJsonResponse(content, ArticleState.OutlineResult.class, "大纲");
        state.setOutline(outlineResult);
        log.info("智能体2：大纲生成成功, sections={}", outlineResult.getSections().size());
    }

    /**
     * agent 3 生成内容
     * @param state AgentState
     * @param streamHandler 流式处理器
     */
    private void agent3GenerateContent(ArticleState state, Consumer<String> streamHandler) {
        String outlineText = GsonUtils.toJson(state.getOutline().getSections());
        String prompt = PromptConstant.AGENT3_CONTENT_PROMPT
                .replace("{mainTitle}", state.getTitle().getMainTitle())
                .replace("{subTitle}", state.getTitle().getSubTitle())
                .replace("{outline}", outlineText);
        String content = callLlmWithStreaming(prompt, streamHandler, SseMessageTypeEnum.AGENT3_STREAMING);
        state.setContent(content);
        log.info("智能体3：正文生成成功, length={}", content.length());
    }


    /**
     * agent 4 生成配图
     * @param state AgentState
     */
    private void agent4AnalyzeImageRequirements(ArticleState state) {
        String prompt = PromptConstant.AGENT4_IMAGE_REQUIREMENTS_PROMPT
                .replace("{mainTitle}", state.getTitle().getMainTitle())
                .replace("{content}", state.getContent());

        String content = callLlm(prompt);
        List<ArticleState.ImageRequirement> imageRequirements = parseJsonListResponse(
                content,
                new TypeToken<List<ArticleState.ImageRequirement>>() {
                },
                "配图需求"
        );
        state.setImageRequirements(imageRequirements);
        log.info("智能体4：配图需求分析成功, count={}", imageRequirements.size());
    }

    /**
     *  agent 5 生成图片
     * @param state AgentState
     * @param streamHandler 流式处理器
     */
    public void agent5GenerateImages(ArticleState state, Consumer<String> streamHandler) {
        List<ArticleState.ImageResult> imageResults = new ArrayList<>();
        for (ArticleState.ImageRequirement requirement : state.getImageRequirements()) {
            log.info("智能体5：开始检索配图, position={}, keywords={}", requirement.getPosition(), requirement.getKeywords());
            String imageUrl = imageSearchService.searchImage(requirement.getKeywords());

            // 降级策略
            ImageMethodEnum method = imageSearchService.getMethod();
            if (StrUtil.hasBlank(imageUrl)) {
                imageUrl = imageSearchService.getFallbackImage(requirement.getPosition());
                method = ImageMethodEnum.PICSUM;
                log.warn("智能体5：图片检索失败, 使用降级方案, position={}", requirement.getPosition());
            }

            // 创建配图结果
            ArticleState.ImageResult imageResult = buildImageResult(requirement, imageUrl, method);
            imageResults.add(imageResult);

            // 推送单张配图
            String imageCompletedMessage = SseMessageTypeEnum.AGENT5_COMPLETE.getStreamingPrefix() + GsonUtils.toJson(imageResult);
            streamHandler.accept(imageCompletedMessage);
            log.info("智能体5：配图检索成功, position={}, method={}", requirement.getPosition(), method.getValue());
        }
        state.setImages(imageResults);
        log.info("智能体5：所有配图生成完成, count={}", imageResults.size());
    }

    private void mergeImagesIntoContent(ArticleState state) {
        String content = state.getContent();
        List<ArticleState.ImageResult> images = state.getImages();
        if (images == null || images.isEmpty()) {
            state.setFullContent(content);
            return;
        }
        StringBuilder sb = new StringBuilder();
        String[] lines = content.split("\n");
        for (String line : lines) {
            sb.append(line).append("\n");
            if (line.startsWith("##")) {
                // ## 标题 （注：## 后面包含一个空格，所以从3开始截取才能直接截取到标题文字部分
                String sectionTitle = line.substring(3).trim();
                insertImageAfterSection(sb, images, sectionTitle);
            }
        }
        state.setFullContent(sb.toString());
        log.info("图文合成完成, fullContentLength={}", sb.length());
    }


    /**
     * 调用大模型（非流式）
     * @param prompt 用户prompt
     * @return llm返回的结果
     */
    private String callLlm(String prompt) {
        ChatResponse chatResponse = dashScopeChatModel.call(new Prompt(new UserMessage(prompt)));
        return chatResponse.getResult().getOutput().getText();
    }


    /**
     * 调用大模型（流式响应）
     * @param prompt 用户prompt
     * @param streamHandler 流式处理器
     * @return llm返回的结果（拼接后的）
     */
    private String callLlmWithStreaming(String prompt, Consumer<String> streamHandler, SseMessageTypeEnum messageType) {
        Flux<ChatResponse> chatResponseFlux = dashScopeChatModel.stream(new Prompt(new UserMessage(prompt)));
        StringBuilder sb = new StringBuilder();
        chatResponseFlux.doOnNext((response) -> {
                    String chunk = response.getResult().getOutput().getText();
                    if (chunk != null && !chunk.isEmpty()) {
                        sb.append(chunk);
                        streamHandler.accept(messageType.getStreamingPrefix() + chunk);
                    }
                })
                .doOnError(error -> log.error("LLM 流式调用失败, messageType={}", messageType, error))
                .blockLast();
        return sb.toString();
    }

    private <T> T parseJsonResponse(String content, Class<T> clazz, String name) {
        try {
            return GsonUtils.fromJson(content, clazz);
        } catch (JsonSyntaxException e) {
            log.error("{}解析失败，content={}", name, content, e);
            throw new RuntimeException(name + "解析失败");
        }
    }

    private <T> T parseJsonListResponse(String content, TypeToken<T> typeToken, String name) {
        try {
            return GsonUtils.fromJson(content, typeToken);
        } catch (JsonSyntaxException e) {
            log.error("{}解析失败，content={}", name, content, e);
            throw new RuntimeException(name + "解析失败");
        }
    }

    private ArticleState.ImageResult buildImageResult(ArticleState.ImageRequirement requirement, String imageUrl, ImageMethodEnum method) {
        ArticleState.ImageResult imageResult = new ArticleState.ImageResult();
        imageResult.setPosition(requirement.getPosition());
        imageResult.setKeywords(requirement.getKeywords());
        imageResult.setMethod(method.getValue());
        imageResult.setDescription(requirement.getType());
        imageResult.setSectionTitle(requirement.getSectionTitle());
        imageResult.setUrl(imageUrl);
        return imageResult;
    }

    private void insertImageAfterSection(StringBuilder fullContent, List<ArticleState.ImageResult> images, String sectionTitle) {
        for (ArticleState.ImageResult image : images) {
            if (image.getPosition() > 1 && image.getSectionTitle() != null && sectionTitle.contains(image.getSectionTitle().trim())) {
                fullContent.append("\n[").append(image.getDescription()).append("](").append(image.getUrl()).append(")\n");
                break;
            }
        }
    }
}
