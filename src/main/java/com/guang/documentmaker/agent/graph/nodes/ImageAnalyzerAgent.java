package com.guang.documentmaker.agent.graph.nodes;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.graph.OverAllState;
import com.alibaba.cloud.ai.graph.action.NodeAction;
import com.guang.documentmaker.constant.PromptConstant;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.ImageMethodEnum;
import com.guang.documentmaker.utils.GsonUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Request;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @Author L.
 * @Date 2026/5/14 11:33
 * @Description TODO
 * @Version 1.0
 */
@Slf4j
@Component
public class ImageAnalyzerAgent implements NodeAction {

    @Resource
    private DashScopeChatModel dashScopeChatModel;
    public static final String INPUT_MAIN_TITLE = "mainTitle";
    public static final String INPUT_CONTENT = "content";
    public static final String INPUT_ENABLE_METHODS = "enableImageMethods";
    public static final String OUTPUT_CONTENT_WITH_PLACEHOLDERS = "contentWithPlaceholders";
    public static final String OUTPUT_IMAGE_REQUIREMENTS = "imageRequirements";

    @Override
    public Map<String, Object> apply(OverAllState state) throws Exception {
        String mainTitle = state.value(INPUT_MAIN_TITLE)
                .map(Object::toString)
                .orElseThrow(() -> new IllegalArgumentException("缺少主标题参数"));

        String content = state.value(INPUT_CONTENT)
                .map(Object::toString)
                .orElseThrow(() -> new IllegalArgumentException("缺少正文内容参数"));
        @SuppressWarnings("unchecked")
        List<String> enabledMethods = state.value(INPUT_ENABLE_METHODS)
                .map(v -> {
                    if (v instanceof List) {
                        return (List<String>) v;
                    }
                    return null;
                })
                .orElse(null);
        log.info("ImageAnalyzerAgent 开始执行: mainTitle={}, enabledMethods={}", mainTitle, enabledMethods);
        // 构建可用配图方式说明
        String availableMethods = buildAvailableMethodsDescription(enabledMethods);
        // 构建各配图方式的详细使用指南（只包含允许的方式）
        String methodUsageGuide = buildMethodUsageGuide(enabledMethods);
        // 构建 prompt
        String prompt = PromptConstant.AGENT4_IMAGE_REQUIREMENTS_PROMPT
                .replace("{mainTitle}", mainTitle)
                .replace("{content}", content)
                .replace("{availableMethods}", availableMethods)
                .replace("{methodUsageGuide}", methodUsageGuide);
        ChatResponse response = dashScopeChatModel.call(new Prompt(new UserMessage(prompt)));
        String responseContent = response.getResult().getOutput().getText();
        ArticleState.Agent4Result agent4Result = GsonUtils.fromJson(responseContent, ArticleState.Agent4Result.class);

        List<ArticleState.ImageRequirement> validatedRequirements = validateAndFilterImageRequirements(agent4Result.getImageRequirements(), enabledMethods);
        log.info("ImageAnalyzerAgent 执行完成: 配图需求数量={}, 验证后数量={}",
                agent4Result.getImageRequirements().size(), validatedRequirements.size());
        return Map.of(OUTPUT_CONTENT_WITH_PLACEHOLDERS, agent4Result.getContentWithPlaceholders(),
                INPUT_CONTENT, agent4Result.getContentWithPlaceholders(),
                OUTPUT_IMAGE_REQUIREMENTS, validatedRequirements);
    }

    private List<ArticleState.ImageRequirement> validateAndFilterImageRequirements(List<ArticleState.ImageRequirement> requirements, List<String> enabledMethods) {
        if (enabledMethods == null || enabledMethods.isEmpty()) {
            return requirements;
        }
        List<ArticleState.ImageRequirement> validatedRequirements = new ArrayList<>();
        for (ArticleState.ImageRequirement requirement : requirements) {
            String imageSource = requirement.getImageSource();
            if (enabledMethods.contains(imageSource)) {
                validatedRequirements.add(requirement);
            } else {
                log.warn("配图需求不符合限制被过滤, position={}, imageSource={}",
                        requirement.getPosition(), imageSource);
                if (!enabledMethods.isEmpty()) {
                    String fallbackSource = enabledMethods.getFirst();
                    requirement.setImageSource(fallbackSource);
                    validatedRequirements.add(requirement);
                    log.info("配图需求已替换为允许的方式, position={}, fallback={}",
                            requirement.getPosition(), fallbackSource);
                }
            }
        }
        return validatedRequirements;
    }

    private String buildMethodUsageGuide(List<String> enabledMethods) {
        List<String> methodsToInclude = (enabledMethods == null || enabledMethods.isEmpty()) ?
                List.of("PEXELS", "NANO_BANANA", "MERMAID", "ICONIFY", "EMOJI_PACK", "SVG_DIAGRAM") : enabledMethods;
        StringBuilder sb = new StringBuilder();
        for (String method : methodsToInclude) {
            String guide = getMethodDetailedGuide(method);
            if (guide != null && !guide.isEmpty()) {
                sb.append(guide).append("\n");
            }
        }
        return sb.toString();
    }

    private String getMethodDetailedGuide(String method) {
        return switch (method) {
            case "PEXELS" -> "- PEXELS: 提供英文搜索关键词(keywords)，要准确、具体。prompt 留空。";
            case "NANO_BANANA" -> "- NANO_BANANA: 提供详细的英文生图提示词(prompt)，描述场景、风格、细节。keywords 留空。";
            case "MERMAID" -> "- MERMAID: 在 prompt 字段生成完整的 Mermaid 代码（如流程图、架构图）。keywords 留空。";
            case "ICONIFY" -> "- ICONIFY: 提供英文图标关键词(keywords)，如：check、arrow、star、heart。prompt 留空。";
            case "EMOJI_PACK" -> "- EMOJI_PACK: 提供中文或英文关键词(keywords)描述表情内容。prompt 留空。";
            case "SVG_DIAGRAM" ->
                    "- SVG_DIAGRAM: 在 prompt 字段描述示意图需求（中文），说明要表达的概念和关系。keywords 留空。";
            default -> null;
        };
    }

    private String buildAvailableMethodsDescription(List<String> enabledMethods) {
        if (enabledMethods == null || enabledMethods.isEmpty()) {
            return getAllMethodsDescription();
        }
        StringBuilder sb = new StringBuilder();
        for (String method : enabledMethods) {
            ImageMethodEnum methodEnum = ImageMethodEnum.getByValue(method);
            if (methodEnum != null && !methodEnum.isFallback()) {
                sb.append("   - ").append(methodEnum.getValue())
                        .append(": ").append(getMethodUsageDescription(methodEnum))
                        .append("\n");
            }
        }
        return sb.toString();
    }

    private String getMethodUsageDescription(ImageMethodEnum method) {
        return switch (method) {
            case PEXELS -> "适合真实场景、产品照片、人物照片、自然风景等写实图片";
            case NANO_BANANA -> "适合创意插画、需要文字渲染、抽象概念、艺术风格等 AI 生成图片";
            case MERMAID -> "适合流程图、架构图、时序图、关系图、甘特图等结构化图表";
            case ICONIFY -> "适合图标、符号、小型装饰性图标（如：箭头、勾选、星星、心形等）";
            case EMOJI_PACK -> "适合表情包、搞笑图片、轻松幽默的配图";
            case SVG_DIAGRAM -> "适合概念示意图、思维导图样式、逻辑关系展示（不涉及精确数据）";
            default -> method.getDescription();
        };
    }

    private String getAllMethodsDescription() {
        return """
                - PEXELS: 适合真实场景、产品照片、人物照片、自然风景等写实图片
                - NANO_BANANA: 适合创意插画、信息图表、需要文字渲染、抽象概念、艺术风格等 AI 生成图片
                - MERMAID: 适合流程图、架构图、时序图、关系图、甘特图等结构化图表
                - ICONIFY: 适合图标、符号、小型装饰性图标（如：箭头、勾选、星星、心形等）
                - EMOJI_PACK: 适合表情包、搞笑图片、轻松幽默的配图
                - SVG_DIAGRAM: 适合概念示意图、思维导图样式、逻辑关系展示（不涉及精确数据）
                """;
    }
}
