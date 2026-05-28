package com.resumelearn.urlshortener.service;

import com.resumelearn.urlshortener.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UrlCacheService {

    private static final String URL_KEY_PREFIX = "url:long:";

    private final StringRedisTemplate redis;
    private final AppProperties appProperties;

    public Optional<String> getLongUrl(String shortCode) {
        String v = redis.opsForValue().get(URL_KEY_PREFIX + shortCode);
        return Optional.ofNullable(v);
    }

    public void put(String shortCode, String longUrl) {
        int ttl = appProperties.getCache().getUrlTtlSeconds();
        redis.opsForValue().set(URL_KEY_PREFIX + shortCode, longUrl, java.time.Duration.ofSeconds(ttl));
    }

    public void evict(String shortCode) {
        redis.delete(URL_KEY_PREFIX + shortCode);
    }
}
