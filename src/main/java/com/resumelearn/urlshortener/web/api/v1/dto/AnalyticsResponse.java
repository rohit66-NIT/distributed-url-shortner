package com.resumelearn.urlshortener.web.api.v1.dto;

import java.time.Instant;

public record AnalyticsResponse(
        String shortCode,
        long totalClicks,
        Instant lastClickAt
) {
}
