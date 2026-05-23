package org.example.carshering.rental.infrastructure.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.example.carshering.common.kafka.KafkaTopics;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration("rentalKafkaTopicConfig")
public class KafkaTopicConfig {

    @Bean
    public NewTopic contractEventsTopic() {
        return TopicBuilder.name(KafkaTopics.CONTRACT_EVENTS).partitions(3).replicas(1).build();
    }
}
