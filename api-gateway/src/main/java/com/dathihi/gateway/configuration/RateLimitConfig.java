package com.dathihi.gateway.configuration;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimitConfig {

    /**
     * Rate limiting based on user's IP address
     */
    @Bean
    public KeyResolver ipKeyResolver() {
        return exchange -> {
            String ip = exchange.getRequest().getRemoteAddress() != null
                    ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress()
                    : "unknown";
            return Mono.just(ip);
        };
    }

    /**
     * Alternative: Rate limiting based on user ID from auth header
     * Uncomment to use this instead of IP-based limiting
     */
    /*
     * @Bean
     * public KeyResolver userKeyResolver() {
     * return exchange -> {
     * String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");
     * return Mono.just(userId != null ? userId : "anonymous");
     * };
     * }
     */
}
