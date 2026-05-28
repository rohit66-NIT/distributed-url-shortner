package com.resumelearn.urlshortener.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * Persisted short URL. {@code shardKey} mirrors a production hashed shard key for MongoDB
 * (e.g. hashed {@code shortCode}) so the model matches how you would shard in a cluster.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "url_mappings")
public class UrlMapping {

    @Id
    private String id;

    @Indexed(unique = true)
    private String shortCode;

    private String longUrl;

    /** User or synthetic id used for consistent-hash routing at creation time. */
    private String routingKey;

    private int logicalShard;

    /** 0..255 — interview stand-in for Mongo chunk routing / hashed shard key. */
    private int shardKey;

    private Instant createdAt;
}
