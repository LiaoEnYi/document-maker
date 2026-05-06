package com.guang.documentmaker.model.enmus;

import cn.hutool.core.util.ObjUtil;
import lombok.Getter;

/**
 * @Author L.
 * @Date 2026/5/4 0:07
 * @Description 权限枚举
 * @Version 1.0
 */
@Getter
public enum UserRoleEnum {
    /**
     * 普通用户
     */
    USER("普通用户", "user"),

    /**
     * 管理员用户
     */
    ADMIN("管理员", "admin");

    private final String text;
    private final String value;

    UserRoleEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    /**
     * 根据 value 获取枚举
     *
     * @param value 枚举值的value
     * @return 枚举值
     */
    public static UserRoleEnum getEnumByValue(String value) {
        if (ObjUtil.isEmpty(value)) {
            return null;
        }
        for (UserRoleEnum anEnum : UserRoleEnum.values()) {
            if (anEnum.value.equals(value)) {
                return anEnum;
            }
        }
        return null;
    }
}
