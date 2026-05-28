package com.resumelearn.urlshortener.hashing;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Virtual-node consistent hash ring. Maps arbitrary routing keys (user id, IP, etc.)
 * to a logical shard index in {@code [0, logicalShards)} for ID generation and
 * for explaining data locality in interviews.
 */
public final class ConsistentHashRing {

    private final SortedMap<Long, Integer> ring = new TreeMap<>();
    private final int logicalShards;
    private final int virtualNodes;

    public ConsistentHashRing(int logicalShards, int virtualNodesPerShard) {
        if (logicalShards < 1) {
            throw new IllegalArgumentException("logicalShards must be >= 1");
        }
        if (virtualNodesPerShard < 1) {
            throw new IllegalArgumentException("virtualNodesPerShard must be >= 1");
        }
        this.logicalShards = logicalShards;
        this.virtualNodes = virtualNodesPerShard;
        rebuild();
    }

    private void rebuild() {
        ring.clear();
        for (int shard = 0; shard < logicalShards; shard++) {
            for (int v = 0; v < virtualNodes; v++) {
                String vnodeKey = "shard-" + shard + "-vnode-" + v;
                ring.put(hash(vnodeKey), shard);
            }
        }
    }

    /**
     * Returns the shard responsible for {@code routingKey}.
     */
    public int shardFor(String routingKey) {
        Objects.requireNonNull(routingKey, "routingKey");
        if (routingKey.isEmpty()) {
            return 0;
        }
        long h = hash(routingKey);
        SortedMap<Long, Integer> tail = ring.tailMap(h);
        long bucketKey = tail.isEmpty() ? ring.firstKey() : tail.firstKey();
        return ring.get(bucketKey);
    }

    public int getLogicalShards() {
        return logicalShards;
    }

    static long hash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            long value = 0;
            for (int i = 0; i < 8; i++) {
                value = (value << 8) | (digest[i] & 0xff);
            }
            return value & Long.MAX_VALUE;
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** For tests / observability */
    Map<Long, Integer> snapshotRing() {
        return Map.copyOf(ring);
    }
}
