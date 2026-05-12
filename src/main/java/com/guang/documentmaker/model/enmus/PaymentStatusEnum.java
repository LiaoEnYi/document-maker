package com.guang.documentmaker.model.enmus;

import lombok.Getter;

/**
 * @Author L.
 * @Date 2026/5/12 9:35
 * @Description TODO
 * @Version 1.0
 */
@Getter
public enum PaymentStatusEnum {
    PENDING("PENDING", "待支付"),
    SUCCEEDED("SUCCEEDED", "支付成功"),
    FAILED("FAILED", "支付失败"),
    REFUNDED("REFUNDED", "已退款");

    private final String value;
    private final String description;

    PaymentStatusEnum(String value, String description) {
        this.value = value;
        this.description = description;
    }

    public static PaymentStatusEnum getByValue(String value) {
        if (value == null) {
            return null;
        }
        for (PaymentStatusEnum statusEnum : values()) {
            if (statusEnum.getValue().equals(value)) {
                return statusEnum;
            }
        }
        return null;
    }

}
