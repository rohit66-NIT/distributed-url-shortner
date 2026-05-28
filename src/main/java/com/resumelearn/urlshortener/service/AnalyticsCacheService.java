package com.resumelearn.urlshortener.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.OptionalLong;

@Service
@RequiredArgsConstructor
public class AnalyticsCacheService {

    private static final String CLICKS_PREFIX = "analytics:clicks:";

    private final StringRedisTemplate redis;

    public void addClicks(String shortCode, long delta) {
        redis.opsForValue().increment(CLICKS_PREFIX + shortCode, delta);
    }

    public void setClicks(String shortCode, long total) {
        redis.opsForValue().set(CLICKS_PREFIX + shortCode, String.valueOf(total));
    }

    public OptionalLong getClicks(String shortCode) {
        String v = redis.opsForValue().get(CLICKS_PREFIX + shortCode);
        if (v == null) {
            return OptionalLong.empty();
        }
        try {
            return OptionalLong.of(Long.parseLong(v));
        } catch (NumberFormatException e) {
            return OptionalLong.empty();
        }
    }
}
