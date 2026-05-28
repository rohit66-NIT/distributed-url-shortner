package com.resumelearn.urlshortener.service;

import com.resumelearn.urlshortener.domain.UrlMapping;
import com.resumelearn.urlshortener.kafka.ClickEvent;
import com.resumelearn.urlshortener.kafka.ClickEventProducer;
import com.resumelearn.urlshortener.repository.UrlAnalyticsRepository;
import com.resumelearn.urlshortener.repository.UrlMappingRepository;
import com.resumelearn.urlshortener.web.api.v1.dto.AnalyticsResponse;
import com.resumelearn.urlshortener.web.api.v1.dto.CreateUrlRequest;
import com.resumelearn.urlshortener.web.api.v1.dto.ShortUrlResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.time.Instant;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class UrlService {

    private final UrlMappingRepository urlMappingRepository;
    private final UrlAnalyticsRepository urlAnalyticsRepository;
    private final ShortCodeGenerator shortCodeGenerator;
    private final UrlCacheService urlCacheService;
    private final AnalyticsCacheService analyticsCacheService;
    private final ClickEventProducer clickEventProducer;

    public ShortUrlResponse shorten(CreateUrlRequest request, String clientIp, String userAgent) {
        String longUrl = normalizeUrl(request.longUrl());
        String routingKey = (request.userId() != null && !request.userId().isBlank())
                ? request.userId()
                : "ip:" + (clientIp != null && !clientIp.isBlank() ? clientIp : "unknown");

        for (int attempt = 0; attempt < 8; attempt++) {
            String code = shortCodeGenerator.nextCode(routingKey);
            int shard = shortCodeGenerator.shardForRoutingKey(routingKey);
            int shardKey = stableShardKey(code);
            UrlMapping mapping = UrlMapping.builder()
                    .id(code)
                    .shortCode(code)
                    .longUrl(longUrl)
                    .routingKey(routingKey)
                    .logicalShard(shard)
                    .shardKey(shardKey)
                    .createdAt(Instant.now())
                    .build();
            try {
                urlMappingRepository.save(mapping);
                urlCacheService.put(code, longUrl);
                return new ShortUrlResponse(code, longUrl, shard, shardKey);
            } catch (DuplicateKeyException ignored) {
                // Extremely rare collision; retry with next sequence value.
            }
        }
        throw new IllegalStateException("Could not allocate short code");
    }

    public URI resolveRedirect(String shortCode, String clientIp, String userAgent) {
        String longUrl = urlCacheService.getLongUrl(shortCode)
                .or(() -> urlMappingRepository.findByShortCode(shortCode).map(UrlMapping::getLongUrl))
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Unknown short code"));

        urlMappingRepository.findByShortCode(shortCode)
                .ifPresent(m -> urlCacheService.put(shortCode, m.getLongUrl()));

        clickEventProducer.publish(new ClickEvent(shortCode, Instant.now(), clientIp, userAgent));
        return URI.create(longUrl);
    }

    public AnalyticsResponse analytics(String shortCode) {
        if (!urlMappingRepository.existsByShortCode(shortCode)) {
            throw new ResponseStatusException(NOT_FOUND, "Unknown short code");
        }
        long clicks = analyticsCacheService.getClicks(shortCode)
                .orElseGet(() -> urlAnalyticsRepository.findByShortCode(shortCode)
                        .map(doc -> {
                            analyticsCacheService.setClicks(shortCode, doc.getTotalClicks());
                            return doc.getTotalClicks();
                        })
                        .orElse(0L));
        Instant lastClick = urlAnalyticsRepository.findByShortCode(shortCode)
                .map(doc -> doc.getLastClickAt())
                .orElse(null);
        return new AnalyticsResponse(shortCode, clicks, lastClick);
    }

    private static String normalizeUrl(String longUrl) {
        String trimmed = longUrl.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return "https://" + trimmed;
        }
        return trimmed;
    }

    private static int stableShardKey(String shortCode) {
        return Math.floorMod(shortCode.hashCode(), 256);
    }
}
