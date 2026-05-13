package com.guang.documentmaker.model.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import org.checkerframework.common.aliasing.qual.NonLeaked;

import java.io.Serializable;

/**
 * @Author L.
 * @Date 2026/5/13 15:18
 * @Description TODO
 * @Version 1.0
 */
@Data
@Builder
@AllArgsConstructor
@NonLeaked
public class StatisticsVO implements Serializable {
    private Long todayCount;
    private Long weekCount;
    private Long monthCount;
    private Long totalCount;
    private Double successRate;
    private Integer avgDurationMs;
    private Long activeUserCount;
    private Long totalUserCount;
    private Long vipUserCount;
    private Long quotaUsed;

}
