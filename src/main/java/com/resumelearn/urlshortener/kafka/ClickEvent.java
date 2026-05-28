package com.resumelearn.urlshortener.kafka;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

public record ClickEvent(
        @JsonProperty("shortCode") String shortCode,
        @JsonProperty("occurredAt") Instant occurredAt,
        @JsonProperty("clientIp") String clientIp,
        @JsonProperty("userAgent") String userAgent
) {
}
