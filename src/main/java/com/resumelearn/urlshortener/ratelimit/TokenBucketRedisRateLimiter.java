package com.resumelearn.urlshortener.ratelimit;

import com.resumelearn.urlshortener.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Token bucket rate limiting stored in Redis (shared across app instances).
 * Uses a small Lua script for atomic check-and-decrement.
 */
@Component
@RequiredArgsConstructor
public class TokenBucketRedisRateLimiter {

    private static final DefaultRedisScript<List> SCRIPT = new DefaultRedisScript<>();
    private static final String LUA = """
            local key = KEYS[1]
            local capacity = tonumber(ARGV[1])
            local refill_per_sec = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local requested = tonumber(ARGV[4])

            local tokens = redis.call('HGET', key, 'tokens')
            local last_refill = redis.call('HGET', key, 'last_refill')

            if tokens == false then
              tokens = capacity
              last_refill = now
            else
              tokens = tonumber(tokens)
              last_refill = tonumber(last_refill)
            end

            local delta = math.max(0, now - last_refill)
            local refill = delta * refill_per_sec
            tokens = math.min(capacity, tokens + refill)
            last_refill = now

            if tokens < requested then
              redis.call('HSET', key, 'tokens', tokens, 'last_refill', last_refill)
              redis.call('EXPIRE', key, 7200)
              return {0, tokens}
            end

            tokens = tokens - requested
            redis.call('HSET', key, 'tokens', tokens, 'last_refill', last_refill)
            redis.call('EXPIRE', key, 7200)
            return {1, tokens}
            """;

    static {
        SCRIPT.setScriptText(LUA);
        SCRIPT.setResultType(List.class);
    }

    private final StringRedisTemplate redis;
    private final AppProperties appProperties;

    public boolean tryAcquire(String clientKey, double tokensRequested) {
        String key = "ratelimit:tb:" + clientKey;
        double now = System.currentTimeMillis() / 1000.0;
        var rl = appProperties.getRateLimit();
        List<?> result = redis.execute(
                SCRIPT,
                Collections.singletonList(key),
                String.valueOf(rl.getCapacity()),
                String.valueOf(rl.getRefillPerSecond()),
                String.valueOf(now),
                String.valueOf(tokensRequested));
        if (result == null || result.isEmpty()) {
            return true;
        }
        Object allowed = result.get(0);
        if (allowed instanceof Number n) {
            return n.intValue() == 1;
        }
        return "1".equals(String.valueOf(allowed));
    }
}
