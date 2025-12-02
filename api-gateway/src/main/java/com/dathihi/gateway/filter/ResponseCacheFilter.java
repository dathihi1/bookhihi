package com.dathihi.gateway.filter;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import com.dathihi.gateway.configuration.CacheConfig;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
public class ResponseCacheFilter implements GlobalFilter, Ordered {

    private final ReactiveRedisTemplate<String, String> redisTemplate;
    private final CacheConfig cacheConfig;
    private final Map<String, Duration> cacheTtlConfig;

    private static final String CACHE_PREFIX = "gateway:cache:";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!cacheConfig.isCacheEnabled()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();

        // Only cache GET requests
        if (!HttpMethod.GET.equals(request.getMethod())) {
            return chain.filter(exchange);
        }

        // Skip caching for authenticated endpoints that might return user-specific data
        if (request.getHeaders().containsKey("Authorization")) {
            String path = request.getURI().getPath();
            // Allow caching public endpoints even with auth header
            if (!isPublicCacheablePath(path)) {
                return chain.filter(exchange);
            }
        }

        String cacheKey = generateCacheKey(request);

        // Try to get from cache first
        return redisTemplate.opsForValue().get(cacheKey)
                .flatMap(cachedResponse -> {
                    log.debug("Cache hit for key: {}", cacheKey);
                    return writeCachedResponse(exchange, cachedResponse);
                })
                .switchIfEmpty(Mono.defer(() -> {
                    log.debug("Cache miss for key: {}", cacheKey);
                    return cacheAndProceed(exchange, chain, cacheKey);
                }));
    }

    private boolean isPublicCacheablePath(String path) {
        return path.startsWith("/api/v1/book/books") ||
               path.startsWith("/api/v1/chapter/chapters");
    }

    private String generateCacheKey(ServerHttpRequest request) {
        String path = request.getURI().getPath();
        String query = request.getURI().getQuery();
        return CACHE_PREFIX + path + (query != null ? "?" + query : "");
    }

    private Duration getTtlForPath(String path) {
        for (Map.Entry<String, Duration> entry : cacheTtlConfig.entrySet()) {
            if (path.startsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return Duration.ofSeconds(cacheConfig.getDefaultTtl());
    }

    private Mono<Void> writeCachedResponse(ServerWebExchange exchange, String cachedResponse) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        response.getHeaders().add("X-Cache", "HIT");
        
        DataBuffer buffer = response.bufferFactory()
                .wrap(cachedResponse.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    private Mono<Void> cacheAndProceed(ServerWebExchange exchange, GatewayFilterChain chain, String cacheKey) {
        ServerHttpResponse originalResponse = exchange.getResponse();
        DataBufferFactory bufferFactory = originalResponse.bufferFactory();

        ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                if (getStatusCode() != null && getStatusCode().is2xxSuccessful()) {
                    if (body instanceof Flux) {
                        Flux<? extends DataBuffer> fluxBody = (Flux<? extends DataBuffer>) body;

                        return super.writeWith(fluxBody.buffer().map(dataBuffers -> {
                            // Join all buffers
                            DataBuffer joinedBuffer = bufferFactory.join(dataBuffers);
                            byte[] content = new byte[joinedBuffer.readableByteCount()];
                            joinedBuffer.read(content);
                            DataBufferUtils.release(joinedBuffer);

                            String responseBody = new String(content, StandardCharsets.UTF_8);

                            // Cache the response asynchronously
                            Duration ttl = getTtlForPath(exchange.getRequest().getURI().getPath());
                            redisTemplate.opsForValue()
                                    .set(cacheKey, responseBody, ttl)
                                    .subscribe(
                                        success -> log.debug("Cached response for key: {} with TTL: {}", cacheKey, ttl),
                                        error -> log.error("Failed to cache response for key: {}", cacheKey, error)
                                    );

                            // Add cache header
                            getHeaders().add("X-Cache", "MISS");

                            return bufferFactory.wrap(content);
                        }));
                    }
                }
                return super.writeWith(body);
            }
        };

        return chain.filter(exchange.mutate().response(decoratedResponse).build());
    }

    @Override
    public int getOrder() {
        return -2; // Run before authentication filter
    }
}




