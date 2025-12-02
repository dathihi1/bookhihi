package com.dathihi.chat.configuration;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic chatMessagesTopic() {
        return TopicBuilder.name("chat.messages")
                .partitions(5)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic chatTypingTopic() {
        return TopicBuilder.name("chat.typing")
                .partitions(3)
                .replicas(1)
                .build();
    }
}
