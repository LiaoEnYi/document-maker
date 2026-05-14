package com.guang.documentmaker.agent.utils;

import com.guang.documentmaker.constant.PromptConstant;
import com.guang.documentmaker.model.enmus.ArticleStyleEnum;

/**
 * @Author L.
 * @Date 2026/5/14 11:26
 * @Description TODO
 * @Version 1.0
 */
public class StylePromptUtil {
    public static String getStylePrompt(String style) {
        if (style == null || style.isEmpty()) {
            return "";
        }
        ArticleStyleEnum styleEnum = ArticleStyleEnum.getEnumByValue(style);
        if (styleEnum == null) {
            return "";
        }
        return switch (styleEnum) {
            case TECH -> PromptConstant.STYLE_TECH_PROMPT;
            case EMOTIONAL -> PromptConstant.STYLE_EMOTIONAL_PROMPT;
            case EDUCATIONAL -> PromptConstant.STYLE_EDUCATIONAL_PROMPT;
            case HUMOROUS -> PromptConstant.STYLE_HUMOROUS_PROMPT;
        };
    }
}
