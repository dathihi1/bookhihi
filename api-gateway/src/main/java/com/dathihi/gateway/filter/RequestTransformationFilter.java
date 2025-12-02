package com.dathihi.gateway.filter;

import java.util.UUID;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class RequestTransformationFilter implements GlobalFilter, Ordered {

    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String REQUEST_TIME_ATTR = "requestStartTime";
    private static final String FORWARDED_FOR_HEADER = "X-Forwarded-For";
    private static final String GATEWAY_HEADER = "X-Gateway";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Record request start time for response timing
        exchange.getAttributes().put(REQUEST_TIME_ATTR, System.currentTimeMillis());

        ServerHttpRequest originalRequest = exchange.getRequest();
        
        // Generate or extract request ID
        String requestId = originalRequest.getHeaders().getFirst(REQUEST_ID_HEADER);
        if (requestId == null || requestId.isEmpty()) {
            requestId = UUID.randomUUID().toString();
        }

        // Generate or extract correlation ID
        String correlationId = originalRequest.getHeaders().getFirst(CORRELATION_ID_HEADER);
        if (correlationId == null || correlationId.isEmpty()) {
            correlationId = UUID.randomUUID().toString();
        }

        // Get client IP
        String clientIp = getClientIp(originalRequest);

        // Log the incoming request
        log.info("Request: {} {} | RequestID: {} | CorrelationID: {} | ClientIP: {}",
                originalRequest.getMethod(),
                originalRequest.getURI().getPath(),
                requestId,
                correlationId,
                clientIp);

        // Build modified request with additional headers
        ServerHttpRequest modifiedRequest = originalRequest.mutate()
                .header(REQUEST_ID_HEADER, requestId)
                .header(CORRELATION_ID_HEADER, correlationId)
                .header(FORWARDED_FOR_HEADER, clientIp)
                .header(GATEWAY_HEADER, "bookhihi-gateway")
                .build();

        // Store IDs in exchange attributes for response filter
        exchange.getAttributes().put(REQUEST_ID_HEADER, requestId);
        exchange.getAttributes().put(CORRELATION_ID_HEADER, correlationId);

        return chain.filter(exchange.mutate().request(modifiedRequest).build());
    }

    private String getClientIp(ServerHttpRequest request) {
        // Check X-Forwarded-For header first (for proxy scenarios)
        String forwardedFor = request.getHeaders().getFirst(FORWARDED_FOR_HEADER);
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            // Return the first IP in the chain (original client)
            return forwardedFor.split(",")[0].trim();
        }

        // Check X-Real-IP header
        String realIp = request.getHeaders().getFirst("X-Real-IP");
        if (realIp != null && !realIp.isEmpty()) {
            return realIp;
        }

        // Fall back to remote address
        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }

        return "unknown";
    }

    @Override
    public int getOrder() {
        return -3; // Run before cache filter and authentication filter
    }
}




