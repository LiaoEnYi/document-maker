package com.guang.documentmaker.controller;

import com.guang.documentmaker.annotation.AuthCheck;
import com.guang.documentmaker.common.BaseResponse;
import com.guang.documentmaker.common.ResultUtils;
import com.guang.documentmaker.constant.UserConstant;
import com.guang.documentmaker.model.vo.StatisticsVO;
import com.guang.documentmaker.service.StatisticsService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @Author L.
 * @Date 2026/5/13 16:00
 * @Description TODO
 * @Version 1.0
 */
@RestController
@RequestMapping("/statistics")
@Slf4j
public class StatisticsController {
    @Resource
    private StatisticsService statisticsService;

    @GetMapping("/overview")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<StatisticsVO> getStatistics() {
        StatisticsVO statistics = statisticsService.getStatistics();
        return ResultUtils.success(statistics);
    }
}
