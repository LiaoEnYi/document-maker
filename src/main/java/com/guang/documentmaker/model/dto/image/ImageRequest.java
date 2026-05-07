package com.guang.documentmaker.model.dto.image;

import lombok.Builder;
import lombok.Data;

/**
 * @Author L.
 * @Date 2026/5/6 21:33
 * @Description TODO
 * @Version 1.0
 */
@Data
@Builder
public class ImageRequest {
    /**
     * 关键词用于网络检索图片
     */
    private String keywords;
    /**
     * 用于AI生成图片提示词
     */
    private String prompt;
    /**
     * 图片位置序号
     */
    private Integer position;

    /**
     * 图片类型（cover/section）
     */
    private String type;

    /**
     * 宽高比（如 16:9, 1:1）
     */
    private String aspectRatio;

    /**
     * 图片风格描述
     */
    private String style;

    public String getEffectiveParam(boolean isAiGenerated) {
        if (isAiGenerated) {
            return prompt != null && !prompt.isEmpty() ? prompt : keywords;
        }
        return keywords != null && !keywords.isEmpty() ? keywords : prompt;
    }
}
