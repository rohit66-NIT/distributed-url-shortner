package com.resumelearn.urlshortener.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumelearn.urlshortener.domain.UrlAnalyticsDocument;
import com.resumelearn.urlshortener.repository.UrlAnalyticsRepository;
import com.resumelearn.urlshortener.service.AnalyticsCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnalyticsEventListener {

    private final ObjectMapper objectMapper;
    private final UrlAnalyticsRepository analyticsRepository;
    private final AnalyticsCacheService analyticsCacheService;

    @KafkaListener(
            topics = "${app.kafka.topics.clicks}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void onClick(String payload) {
        try {
            ClickEvent event = objectMapper.readValue(payload, ClickEvent.class);
            Instant now = Instant.now();
            analyticsRepository.findByShortCode(event.shortCode())
                    .map(existing -> {
                        existing.setTotalClicks(existing.getTotalClicks() + 1);
                        existing.setLastClickAt(event.occurredAt());
                        existing.setUpdatedAt(now);
                        return analyticsRepository.save(existing);
                    })
                    .orElseGet(() -> analyticsRepository.save(UrlAnalyticsDocument.builder()
                            .shortCode(event.shortCode())
                            .totalClicks(1)
                            .lastClickAt(event.occurredAt())
                            .updatedAt(now)
                            .build()));

            analyticsCacheService.addClicks(event.shortCode(), 1);
        } catch (Exception e) {
            log.error("Analytics consumer failed: {}", e.getMessage());
        }
    }
}
