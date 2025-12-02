package com.dathihi.gateway.filter;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@Slf4j
public class ResponseTransformationFilter implements GlobalFilter, Ordered {

    private static final String REQUEST_ID_HEADER = "X-Request-ID";
    private static final String CORRELATION_ID_HEADER = "X-Correlation-ID";
    private static final String REQUEST_TIME_ATTR = "requestStartTime";
    private static final String RESPONSE_TIME_HEADER = "X-Response-Time";
    private static final String GATEWAY_VERSION_HEADER = "X-Gateway-Version";

    // Sensitive headers to remove from downstream responses
    private static final List<String> SENSITIVE_HEADERS = Arrays.asList(
            "X-Powered-By",
            "Server",
            "X-AspNet-Version",
            "X-AspNetMvc-Version"
    );

    @Value("${app.gateway.version:1.0.0}")
    private String gatewayVersion;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            ServerHttpResponse response = exchange.getResponse();
            HttpHeaders headers = response.getHeaders();

            // Add Request ID to response
            String requestId = exchange.getAttribute(REQUEST_ID_HEADER);
            if (requestId != null) {
                headers.add(REQUEST_ID_HEADER, requestId);
            }

            // Add Correlation ID to response
            String correlationId = exchange.getAttribute(CORRELATION_ID_HEADER);
            if (correlationId != null) {
                headers.add(CORRELATION_ID_HEADER, correlationId);
            }

            // Calculate and add response time
            Long startTime = exchange.getAttribute(REQUEST_TIME_ATTR);
            if (startTime != null) {
                long responseTime = System.currentTimeMillis() - startTime;
                headers.add(RESPONSE_TIME_HEADER, responseTime + "ms");
                
                // Log response details
                log.info("Response: {} {} | Status: {} | Time: {}ms | RequestID: {}",
                        exchange.getRequest().getMethod(),
                        exchange.getRequest().getURI().getPath(),
                        response.getStatusCode(),
                        responseTime,
                        requestId);
            }

            // Add Gateway version header
            headers.add(GATEWAY_VERSION_HEADER, gatewayVersion);

            // Remove sensitive headers from downstream services
            SENSITIVE_HEADERS.forEach(headers::remove);
        }));
    }

    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE; // Run last
    }
}




