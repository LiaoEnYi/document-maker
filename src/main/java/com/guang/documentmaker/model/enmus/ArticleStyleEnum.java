package com.guang.documentmaker.model.enmus;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/8 15:45
 * @Description TODO
 * @Version 1.0
 */
@Getter
public enum ArticleStyleEnum {
    TECH("tech", "科技风格"),
    EMOTIONAL("emotional", "情感风格"),
    EDUCATIONAL("educational", "教育风格"),
    HUMOROUS("humorous", "轻松幽默风格");

    private final String value;
    private final String text;

    ArticleStyleEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }

    public static List<String> getValues() {
        return Arrays.stream(values())
                .map(ArticleStyleEnum::getValue)
                .toList();
    }

    public static ArticleStyleEnum getEnumByValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        for (ArticleStyleEnum anEnum : values()) {
            if (anEnum.value.equals(value)) {
                return anEnum;
            }
        }
        return null;
    }

    public static boolean isValid(String value) {
        if (value == null || value.isEmpty()) {
            return true;
        }
        return getEnumByValue(value) != null;
    }
}
