package com.guang.documentmaker.service.impl;

import com.guang.documentmaker.common.ResultUtils;
import com.guang.documentmaker.constant.RedisConstant;
import com.guang.documentmaker.constant.UserConstant;
import com.guang.documentmaker.mapper.ArticleMapper;
import com.guang.documentmaker.mapper.UserMapper;
import com.guang.documentmaker.model.enmus.ArticleStatusEnum;
import com.guang.documentmaker.model.entity.Article;
import com.guang.documentmaker.model.entity.User;
import com.guang.documentmaker.model.vo.StatisticsVO;
import com.guang.documentmaker.service.AgentLogService;
import com.guang.documentmaker.service.StatisticsService;
import com.mybatisflex.core.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.guang.documentmaker.constant.RedisConstant.STATISTICS_CACHE_EXPIRE_HOURS;
import static com.guang.documentmaker.constant.RedisConstant.STATISTICS_CACHE_KEY;

/**
 * @Author L.
 * @Date 2026/5/13 15:22
 * @Description TODO
 * @Version 1.0
 */
@Service
@Slf4j
public class StatisticsServiceImpl implements StatisticsService {

    @Resource
    private ArticleMapper articleMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private AgentLogService agentLogService;
    @Resource
    private RedisTemplate<String, Object> redisTemplate;

    @Override
    public StatisticsVO getStatistics() {
        StatisticsVO cachedStats = (StatisticsVO) redisTemplate.opsForValue().get(STATISTICS_CACHE_KEY);
        if (cachedStats != null) {
            log.info("从缓存获取统计数据");
            return cachedStats;
        }
        // 计算统计数据
        Long todayCount = countArticlesByDataRange(getTodayStart(), LocalDateTime.now());
        Long weekCount = countArticlesByDataRange(getWeekStart(), LocalDateTime.now());
        Long monthCount = countArticlesByDataRange(getMonthStart(), LocalDateTime.now());
        Long totalCount = countTotalArticles();
        Double successRate = calculateSuccessRate();
        Integer avgDurationMs = calculateAvgDuration();
        Long activeUserCount = countActiveUsers(getWeekStart());
        Long totalUserCount = countTotalUsers();
        Long vipUserCount = countVipUsers();
        Long quotaUsed = calculateQuotaUsed();
        StatisticsVO statistics = StatisticsVO.builder()
                .todayCount(todayCount)
                .weekCount(weekCount)
                .monthCount(monthCount)
                .totalCount(totalCount)
                .successRate(successRate)
                .avgDurationMs(avgDurationMs)
                .activeUserCount(activeUserCount)
                .totalUserCount(totalUserCount)
                .vipUserCount(vipUserCount)
                .quotaUsed(quotaUsed)
                .build();
        redisTemplate.opsForValue().set(STATISTICS_CACHE_KEY, statistics, STATISTICS_CACHE_EXPIRE_HOURS, TimeUnit.HOURS);
        log.info("统计数据已缓存，过期时间: {} 小时", STATISTICS_CACHE_EXPIRE_HOURS);

        return statistics;
    }

    private Long calculateQuotaUsed() {
        return null;
    }

    private Long countVipUsers() {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("userRole", UserConstant.VIP_ROLE);
        return userMapper.selectCountByQuery(queryWrapper);
    }

    private Long countTotalUsers() {
        return userMapper.selectCountByQuery(QueryWrapper.create());
    }

    private Long countActiveUsers(LocalDateTime weekStart) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .ge("createTime", weekStart);
        try {
            List<Article> articles = articleMapper.selectListByQuery(queryWrapper);
            return articles.stream()
                    .map(Article::getUserId)
                    .distinct()
                    .count();
        } catch (Exception e) {
            log.warn("统计活跃用户失败", e);
        }
        return 0L;
    }

    private Integer calculateAvgDuration() {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("status", ArticleStatusEnum.COMPLETED.getValue())
                .isNotNull("completedTime");
        try {
            List<Article> completedArticles = articleMapper.selectListByQuery(queryWrapper);
            if (completedArticles == null || completedArticles.isEmpty()) {
                return 0;
            }
            double avgDuration = completedArticles.stream()
                    .filter(article -> article.getCreateTime() != null && article.getCompletedTime() != null)
                    .mapToLong(article -> {
                        long createMills = Timestamp.valueOf(article.getCreateTime()).getTime();
                        long completedMills = Timestamp.valueOf(article.getCompletedTime()).getTime();
                        return completedMills - createMills;
                    })
                    .average()
                    .orElse(0.0);
            return (int) avgDuration;
        } catch (Exception e) {
            log.warn("计算平均耗时失败", e);
        }
        return 0;
    }

    private Double calculateSuccessRate() {
        Long totalCount = countTotalArticles();
        if (totalCount == 0) {
            return 0.0;
        }
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("status", ArticleStatusEnum.COMPLETED.getValue());
        long successCount = articleMapper.selectCountByQuery(queryWrapper);
        return (successCount / totalCount.doubleValue()) * 100;
    }

    private Long countTotalArticles() {
        return articleMapper.selectCountByQuery(QueryWrapper.create());
    }

    private LocalDateTime getMonthStart() {
        LocalDate today = LocalDate.now();
        LocalDate firstDay = today.withDayOfMonth(1);
        return LocalDateTime.of(firstDay, LocalTime.MIN);
    }

    private LocalDateTime getWeekStart() {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1);
        return LocalDateTime.of(monday, LocalTime.MIN);

    }

    private Long countArticlesByDataRange(LocalDateTime todayStart, LocalDateTime end) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .ge("createTime", todayStart)
                .le("createTime", end);
        return articleMapper.selectCountByQuery(queryWrapper);
    }

    private LocalDateTime getTodayStart() {
        return LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
    }
}
