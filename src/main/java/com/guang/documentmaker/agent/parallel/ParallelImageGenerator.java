package com.guang.documentmaker.agent.parallel;

import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.guang.documentmaker.agent.context.StreamHandlerContext;
import com.guang.documentmaker.agent.tool.ImageGenerationTool;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.SseMessageTypeEnum;
import com.guang.documentmaker.model.entity.Article;
import com.guang.documentmaker.utils.GsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * @Author L.
 * @Date 2026/5/14 13:05
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Component
public class ParallelImageGenerator implements NodeAction {
    @Resource
    private ImageGenerationTool imageGenerationTool;

    public static final String INPUT_IMAGE_REQUIREMENTS = "imageRequirements";
    public static final String OUTPUT_IMAGES = "images";

    @Override
    public Map<String, Object> apply(OverAllState state) throws Exception {
        @SuppressWarnings("nochecked")
        List<ArticleState.ImageRequirement> imageRequirements = state.value(INPUT_IMAGE_REQUIREMENTS)
                .map(v -> {
                    if (v instanceof List) {
                        List<?> list = (List<?>) v;
                        if (list.isEmpty()) {
                            return new ArrayList<ArticleState.ImageRequirement>();
                        }
                        if (list.getFirst() instanceof ArticleState.ImageRequirement) {
                            return (List<ArticleState.ImageRequirement>) v;
                        }
                        return covertToImageRequirements(list);
                    }
                    return new ArrayList<ArticleState.ImageRequirement>();
                })
                .orElse(new ArrayList<>());
        Consumer<String> streamHandler = StreamHandlerContext.get();
        log.info("ParallelImageGenerator 开始执行: 配图需求数量={}", imageRequirements.size());
        if (imageRequirements.isEmpty()) {
            log.info("没有配图需求，跳过图片生成");
            return Map.of(OUTPUT_IMAGES, new ArrayList<>());
        }
        // 按照图片来源分组 imageSource
        Map<String, List<ArticleState.ImageRequirement>> groupBySource = imageRequirements.stream()
                .collect(Collectors.groupingBy(ArticleState.ImageRequirement::getImageSource));
        log.info("配图需求按类型分组：{}", groupBySource.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        e -> e.getValue().size()
                )));
        // 并行执行不同类型的图片生成
        List<ArticleState.ImageResult> allImages = executeParallel(groupBySource, streamHandler);
        // 按照position进行排序
        allImages.sort((a, b) -> {
            Integer posA = a.getPosition() != null ? a.getPosition() : 0;
            Integer posB = b.getPosition() != null ? b.getPosition() : 0;
            return posA.compareTo(posB);
        });

        log.info("ParallelImageGenerator 执行完成：成功生成 {} 张图片", allImages.size());
        return Map.of(OUTPUT_IMAGES, allImages);
    }

    private List<ArticleState.ImageResult> executeParallel(Map<String, List<ArticleState.ImageRequirement>> groupBySource, Consumer<String> streamHandler) {
        // 使用线程安全的集合来收集结果
        CopyOnWriteArrayList<ArticleState.ImageResult> allImages = new CopyOnWriteArrayList<>();
        // 为每一种 imageSource 创建异步任务并行执行
        List<CompletableFuture<Void>> futures = groupBySource.entrySet().stream()
                .map(entry -> CompletableFuture.runAsync(() -> {
                    String imageSource = entry.getKey();
                    List<ArticleState.ImageRequirement> requirements = entry.getValue();
                    log.info("开始处理 {} 类型的图片，数量 {} ", imageSource, requirements.size());
                    // 同一类型的 imageSource 串行执行
                    for (ArticleState.ImageRequirement req : requirements) {
                        try {
                            ImageGenerationTool.ImageGenerationResult result = imageGenerationTool.generationImageDirect(
                                    req.getImageSource(),
                                    req.getKeywords(),
                                    req.getPrompt(),
                                    req.getPosition(),
                                    req.getType(),
                                    req.getSectionTitle(),
                                    req.getPlaceholderId()
                            );
                            if (result.isSuccess()) {
                                ArticleState.ImageResult imageResult = covertToImageResult(result);
                                allImages.add(imageResult);
                                // 推送单张图片生成完成消息
                                if (streamHandler != null) {
                                    String message = SseMessageTypeEnum.IMAGE_COMPLETE.getStreamingPrefix() + GsonUtils.toJson(imageResult);
                                    streamHandler.accept(message);
                                }
                                log.info("图片生成成功：imageResource={},position={}", imageSource, req.getPosition());
                            }
                        } catch (Exception e) {
                            log.error("图片生成异常：imageSource={},position={}", imageSource, req.getPosition(), e);
                        }
                    }
                }))
                .toList();
        // 等待所有任务完成
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        return new ArrayList<>(allImages);
    }

    private ArticleState.ImageResult covertToImageResult(ImageGenerationTool.ImageGenerationResult result) {
        ArticleState.ImageResult imageResult = new ArticleState.ImageResult();
        imageResult.setPosition(result.getPosition());
        imageResult.setUrl(result.getUrl());
        imageResult.setMethod(result.getMethod());
        imageResult.setKeywords(result.getKeywords());
        imageResult.setSectionTitle(result.getSectionTitle());
        imageResult.setDescription(result.getDescription());
        imageResult.setPlaceholderId(result.getPlaceholderId());
        return imageResult;
    }

    private List<ArticleState.ImageRequirement> covertToImageRequirements(List<?> list) {
        List<ArticleState.ImageRequirement> results = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof ArticleState.ImageRequirement) {
                results.add((ArticleState.ImageRequirement) item);
            } else if (item instanceof Map) {
                String json = GsonUtils.toJson(item);
                ArticleState.ImageRequirement imageRequirement = GsonUtils.fromJson(json, ArticleState.ImageRequirement.class);
                results.add(imageRequirement);
            }
        }
        return results;
    }
}
