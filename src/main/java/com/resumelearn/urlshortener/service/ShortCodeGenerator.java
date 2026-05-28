package com.resumelearn.urlshortener.service;

import com.resumelearn.urlshortener.hashing.Base62;
import com.resumelearn.urlshortener.hashing.ConsistentHashRing;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Distributed-friendly IDs: consistent hash picks a logical shard; Redis {@code INCR}
 * per shard yields monotonic sequences. Compact encoding → short code.
 */
@Component
@RequiredArgsConstructor
public class ShortCodeGenerator {

    private static final String SEQ_PREFIX = "idgen:shard:";

    private final ConsistentHashRing hashRing;
    private final StringRedisTemplate redis;

    public String nextCode(String routingKey) {
        int shard = hashRing.shardFor(routingKey);
        Long counter = redis.opsForValue().increment(SEQ_PREFIX + shard);
        if (counter == null) {
            throw new IllegalStateException("Redis INCR returned null");
        }
        long compact = ((long) shard << 40) | (counter & 0xFF_FFFF_FFFFL);
        return Base62.encode(compact);
    }

    public int shardForRoutingKey(String routingKey) {
        return hashRing.shardFor(routingKey);
    }
}
