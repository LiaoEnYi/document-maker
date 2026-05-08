package com.guang.documentmaker.model.dto.article;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/6 13:32
 * @Description state
 * @Version 1.0
 */
@Data
public class ArticleState implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    /**
     * 任务ID
     */
    private String taskId;

    /**
     * 选题
     */
    private String topic;

    /**
     * 标题结果（智能体1输出）
     */
    private TitleResult title;

    /**
     * 大纲结果（智能体2输出）
     */
    private OutlineResult outline;

    /**
     * 正文内容（智能体3输出）
     */
    private String content;

    /**
     * 配图需求列表（智能体4输出）
     */
    private List<ImageRequirement> imageRequirements;

    /**
     * 封面图 URL（单独存储，同时 images 列表中的 position=1 也是封面图）
     */
    private String coverImage;

    /**
     * 配图结果列表（智能体5输出）
     */
    private List<ImageResult> images;

    /**
     * 允许的配图方式列表（为空表示支持所有方式）
     */
    private List<String> enabledImageMethods;

    /**
     * 完整图文内容（合成后）
     */
    private String fullContent;

    /**
     * 文章生成风格
     */
    private String style;

    /**
     * 当前阶段
     */
    private String phase;

    /**
     * 用户补充描述
     */
    private String userDescription;

    private List<TitleOption> titleOptions;
    /**
     * 标题结果
     */
    @Data
    public static class TitleResult implements Serializable {
        private String mainTitle;
        private String subTitle;
    }

    /**
     * 大纲结果
     */
    @Data
    public static class OutlineResult implements Serializable {
        private List<OutlineSection> sections;
    }

    /**
     * 大纲章节
     */
    @Data
    public static class OutlineSection implements Serializable {
        private Integer section;
        private String title;
        /**
         * 要点
         */
        private List<String> points;
    }

    /**
     * 配图需求
     */
    @Data
    public static class ImageRequirement implements Serializable {
        private Integer position;
        private String type;
        private String sectionTitle;
        private String keywords;
        /**
         * 图片来源：PEXELS（图库检索）或 NANO_BANANA（AI 生图）
         */
        private String imageSource;
        /**
         * AI 生图提示词（当 imageSource 为 NANO_BANANA 时使用）
         */
        private String prompt;
        /**
         * 占位符ID，用于在正文中定位插入位置，格式：{{IMAGE_PLACEHOLDER_N}}
         */
        private String placeholderId;
    }

    /**
     * 配图结果
     */
    @Data
    public static class ImageResult implements Serializable {
        private Integer position;
        private String url;
        private String method;
        private String keywords;
        private String sectionTitle;
        private String description;
        private String placeholderId;
    }

    @Data
    public static class Agent4Result implements Serializable {
        private String contentWithPlaceholders;
        private List<ImageRequirement> imageRequirements;
    }

    /**
     * 标题方案
     */
    @Data
    public static class TitleOption implements Serializable {
        private String mainTitle;
        private String subTitle;
    }
}