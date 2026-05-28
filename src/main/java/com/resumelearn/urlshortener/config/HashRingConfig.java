package com.resumelearn.urlshortener.config;

import com.resumelearn.urlshortener.hashing.ConsistentHashRing;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class HashRingConfig {

    private final AppProperties appProperties;

    public HashRingConfig(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Bean
    public ConsistentHashRing consistentHashRing() {
        var id = appProperties.getIdGeneration();
        return new ConsistentHashRing(id.getLogicalShards(), id.getVirtualNodes());
    }
}
