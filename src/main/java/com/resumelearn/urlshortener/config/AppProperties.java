package com.resumelearn.urlshortener.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Api api = new Api();
    private Cache cache = new Cache();
    private RateLimit rateLimit = new RateLimit();
    private IdGeneration idGeneration = new IdGeneration();
    private Kafka kafka = new Kafka();



    @Data
    public static class Api {
        private String versionPrefix = "/api/v1";
    }

    @Data
    public static class Cache {
        private int urlTtlSeconds = 3600;
    }

    @Data
    public static class RateLimit {
        private int capacity = 100;
        private double refillPerSecond = 10.0;
    }

    @Data
    public static class IdGeneration {
        private int virtualNodes = 128;
        private int logicalShards = 64;
    }

    @Data
    public static class Kafka {
        private Topics topics = new Topics();

        @Data
        public static class Topics {
            private String clicks = "url-clicks";
        }
    }
}
