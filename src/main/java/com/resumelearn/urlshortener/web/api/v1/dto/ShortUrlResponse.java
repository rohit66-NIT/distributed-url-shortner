package com.resumelearn.urlshortener.web.api.v1.dto;

public record ShortUrlResponse(
        String shortCode,
        String longUrl,
        int logicalShard,
        int shardKey
) {
}
