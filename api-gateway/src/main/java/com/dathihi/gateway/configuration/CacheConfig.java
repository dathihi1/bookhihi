package com.dathihi.gateway.configuration;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import lombok.Getter;

@Configuration
@Getter
public class CacheConfig {

    @Value("${cache.enabled:true}")
    private boolean cacheEnabled;

    @Value("${cache.ttl.books:300}")
    private long booksTtl;

    @Value("${cache.ttl.chapters:600}")
    private long chaptersTtl;

    @Value("${cache.ttl.default:60}")
    private long defaultTtl;

    @Bean
    @org.springframework.context.annotation.Primary
    public ReactiveRedisTemplate<String, String> reactiveRedisTemplate(
            ReactiveRedisConnectionFactory connectionFactory) {
        RedisSerializationContext<String, String> serializationContext = RedisSerializationContext
                .<String, String>newSerializationContext(new StringRedisSerializer())
                .key(new StringRedisSerializer())
                .value(new StringRedisSerializer())
                .hashKey(new StringRedisSerializer())
                .hashValue(new StringRedisSerializer())
                .build();

        return new ReactiveRedisTemplate<>(connectionFactory, serializationContext);
    }

    @Bean
    public Map<String, Duration> cacheTtlConfig() {
        Map<String, Duration> ttlConfig = new HashMap<>();
        ttlConfig.put("/api/v1/book", Duration.ofSeconds(booksTtl));
        ttlConfig.put("/api/v1/chapter", Duration.ofSeconds(chaptersTtl));
        ttlConfig.put("/api/v1/comment", Duration.ofSeconds(defaultTtl));
        return ttlConfig;
    }
}


