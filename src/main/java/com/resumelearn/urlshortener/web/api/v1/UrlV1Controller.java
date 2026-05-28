package com.resumelearn.urlshortener.web.api.v1;

import com.resumelearn.urlshortener.service.UrlService;
import com.resumelearn.urlshortener.web.api.v1.dto.AnalyticsResponse;
import com.resumelearn.urlshortener.web.api.v1.dto.CreateUrlRequest;
import com.resumelearn.urlshortener.web.api.v1.dto.ShortUrlResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;

@RestController
@RequestMapping("/api/v1/urls")
@RequiredArgsConstructor
public class UrlV1Controller {

    private final UrlService urlService;

    @PostMapping
    public ResponseEntity<ShortUrlResponse> create(
            @Valid @RequestBody CreateUrlRequest body,
            @RequestHeader(value = "User-Agent", required = false) String userAgent,
            HttpServletRequest request) {
        String clientIp = clientIp(request);
        ShortUrlResponse created = urlService.shorten(body, clientIp, userAgent);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("Api-Version", "1")
                .header(HttpHeaders.LOCATION, "/api/v1/urls/" + created.shortCode() + "/redirect")
                .body(created);
    }

    @GetMapping("/{shortCode}/redirect")
    public ResponseEntity<Void> redirect(
            @PathVariable String shortCode,
            @RequestHeader(value = "User-Agent", required = false, defaultValue = "") String userAgent,
            HttpServletRequest request) {
        String clientIp = clientIp(request);
        URI location = urlService.resolveRedirect(shortCode, clientIp, userAgent);
        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Api-Version", "1")
                .location(location)
                .build();
    }

    @GetMapping("/{shortCode}/analytics")
    public ResponseEntity<AnalyticsResponse> analytics(@PathVariable String shortCode) {
        AnalyticsResponse body = urlService.analytics(shortCode);
        return ResponseEntity.ok()
                .header("Api-Version", "1")
                .body(body);
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
