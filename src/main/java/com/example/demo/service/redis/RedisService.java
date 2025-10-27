package com.example.demo.service.redis;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RedisService {

    private final static String TASK_KEY = "task:pending";
    private final RedisTemplate<String, String> redisTemplate;

    // 取得已到期的 tasks, 並依照時間由小到大排序
    public Set<String> getDueTaskIds() {
        return redisTemplate.opsForZSet().rangeByScore(
                TASK_KEY, 0, Instant.now().plus(2, ChronoUnit.HOURS).toEpochMilli());
    }

    // 新增pending task到redis
    public void addPendingTask(String taskId, Instant executeAt) {
        long score = executeAt.toEpochMilli();
        redisTemplate.opsForZSet().add(TASK_KEY, taskId, score);
    }

    // 移除被執行過的task
    public void removePendingTask(String taskId) {
        redisTemplate.opsForZSet().remove(TASK_KEY, taskId);
    }
}
