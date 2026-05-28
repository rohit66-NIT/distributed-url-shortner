package com.resumelearn.urlshortener.kafka;

import com.resumelearn.urlshortener.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
@RequiredArgsConstructor
public class KafkaTopicConfig {

    private final AppProperties appProperties;

    @Bean
    public NewTopic urlClicksTopic() {
        return TopicBuilder.name(appProperties.getKafka().getTopics().getClicks())
                .partitions(3)
                .replicas(1)
                .build();
    }
}
