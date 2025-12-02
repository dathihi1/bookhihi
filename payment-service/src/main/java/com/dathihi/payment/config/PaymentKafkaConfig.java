package com.dathihi.payment.config;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.*;

import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableKafka
public class PaymentKafkaConfig {

    @Value("${spring.kafka.bootstrap-servers}")
    private String bootstrapServers;

    // Producer Configuration
    @Bean
    public ProducerFactory<String, Object> paymentEventProducerFactory() {
        Map<String, Object> configProps = new HashMap<>();
        configProps.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        configProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        configProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, org.springframework.kafka.support.serializer.JsonSerializer.class);
        configProps.put(ProducerConfig.ACKS_CONFIG, "all");
        configProps.put(ProducerConfig.RETRIES_CONFIG, 3);
        configProps.put(ProducerConfig.ENABLE_IDEMPOTENCE_CONFIG, true);
        configProps.put(ProducerConfig.BATCH_SIZE_CONFIG, 16);
        configProps.put(ProducerConfig.LINGER_MS_CONFIG, 20);
        configProps.put(ProducerConfig.BUFFER_MEMORY_CONFIG, 33554432);
        configProps.put(ProducerConfig.COMPRESSION_TYPE_CONFIG, "snappy");
        configProps.put(ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG, 30000);

        return new DefaultKafkaProducerFactory<>(configProps);
    }

    @Bean
    public KafkaTemplate<String, Object> paymentEventKafkaTemplate() {
        return new KafkaTemplate<>(paymentEventProducerFactory());
    }

    // Consumer Configuration
    @Bean
    public ConsumerFactory<String, Object> paymentConsumerFactory() {
        Map<String, Object> props = new HashMap<>();
        props.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "payment-service");
        props.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        props.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, org.springframework.kafka.support.serializer.JsonDeserializer.class);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 500);
        props.put(ConsumerConfig.SESSION_TIMEOUT_MS_CONFIG, 30000);
        props.put(ConsumerConfig.HEARTBEAT_INTERVAL_MS_CONFIG, 3000);
        props.put(ConsumerConfig.MAX_PARTITION_FETCH_BYTES_CONFIG, 1048576);
        props.put(ConsumerConfig.FETCH_MAX_WAIT_MS_CONFIG, 500);
        props.put(ConsumerConfig.ISOLATION_LEVEL_CONFIG, "read_committed");
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
        props.put(ConsumerConfig.AUTO_COMMIT_INTERVAL_MS_CONFIG, 1000);

        return new DefaultKafkaConsumerFactory<>(props);
    }

    // Queue Consumer Configuration (for payment processing)
    @Bean
    public ConsumerFactory<String, Object> paymentQueueConsumerFactory() {
        Map<String, Object> props = new HashMap<>(paymentConsumerFactory().getConfigurationProperties());
        props.put(ConsumerConfig.GROUP_ID_CONFIG, "payment-queue-processor");
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        props.put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, 50); // Lower for queue processing
        props.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, true);

        return new DefaultKafkaConsumerFactory<>(props);
    }

    // Listener Container Factory
    @Bean
    public ConcurrentKafkaListenerContainerFactory<String, Object> kafkaListenerContainerFactory() {
        ConcurrentKafkaListenerContainerFactory<String, Object> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(paymentConsumerFactory());
        factory.setContainerProperties().setAckMode(AckMode.MANUAL);
        factory.getContainerProperties().setConcurrencyLevel(3);
        factory.getContainerProperties().setPollTimeout(30000);
        factory.getContainerProperties().setAutoStartup(true);
        return factory;
    }

    // Payment Events Topics
    @Bean
    public org.springframework.kafka.core.NewTopic paymentEventsTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.events", 3, (short) 1);
    }

    @Bean
    public org.springframework.kafka.core.NewTopic paymentTransactionsTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.transactions", 3, (short) 1);
    }

    @Bean
    public org.springframework.kafka.core.NewTopic paymentNotificationsTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.notifications", 3, (short) 1);
    }

    // Payment Queue Topics (for queue processing)
    @Bean
    public org.springframework.kafka.core.NewTopic paymentQueueTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.queue", 3, (short) 1);
    }

    @Bean
    public org.springframework.kafka.core.NewTopic paymentQueueEventsTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.queue.events", 3, (short) 1);
    }

    // Retry Topic (for failed payments)
    @Bean
    public org.springframework.kafka.core.NewTopic paymentRetryTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.retry", 3, (short) 1);
    }

    // DLQ Topic (for dead letter queue)
    @Bean
    public org.springframework.kafka.core.NewTopic paymentDlqTopic() {
        return new org.springframework.kafka.core.NewTopic("payment.dlq", 3, (short) 1);
    }
}