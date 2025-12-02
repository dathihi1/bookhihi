package com.dathihi.chapter.config;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
@EnableCaching
public class CacheConfig {

    public static final String CHAPTER_CONTENT_CACHE = "chapterContent";
    public static final String CHAPTER_LIST_CACHE = "chapterList";
    public static final String CHAPTER_METADATA_CACHE = "chapterMetadata";

    @Value("${cache.chapter.content-ttl:3600}")
    private long contentTtl;

    @Value("${cache.chapter.metadata-ttl:300}")
    private long metadataTtl;

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory redisConnectionFactory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .serializeKeysWith(
                        RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(
                        new GenericJackson2JsonRedisSerializer()))
                .disableCachingNullValues();

        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();

        // Chapter content cache - longer TTL (1 hour by default)
        cacheConfigurations.put(CHAPTER_CONTENT_CACHE, defaultConfig.entryTtl(Duration.ofSeconds(contentTtl)));

        // Chapter list cache - shorter TTL (5 minutes by default)
        cacheConfigurations.put(CHAPTER_LIST_CACHE, defaultConfig.entryTtl(Duration.ofSeconds(metadataTtl)));

        // Chapter metadata cache - same as list
        cacheConfigurations.put(CHAPTER_METADATA_CACHE, defaultConfig.entryTtl(Duration.ofSeconds(metadataTtl)));

        return RedisCacheManager.builder(redisConnectionFactory)
                .cacheDefaults(defaultConfig.entryTtl(Duration.ofMinutes(10)))
                .withInitialCacheConfigurations(cacheConfigurations)
                .build();
    }
}
