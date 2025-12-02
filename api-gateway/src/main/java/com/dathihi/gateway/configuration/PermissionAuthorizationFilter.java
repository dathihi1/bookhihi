package com.dathihi.gateway.configuration;

import java.text.ParseException;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ServerWebExchange;

import com.dathihi.gateway.dto.ApiResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PermissionAuthorizationFilter implements GlobalFilter, Ordered {

    ObjectMapper objectMapper;
    Map<String, Set<String>> routePermissions;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        String method = request.getMethod().name();

        // Check if route requires permissions
        String routeKey = findMatchingRoute(method, path);
        if (routeKey == null) {
            return chain.filter(exchange); // No permission required
        }

        Set<String> requiredPermissions = routePermissions.get(routeKey);
        if (requiredPermissions == null || requiredPermissions.isEmpty()) {
            return chain.filter(exchange);
        }

        // Extract permissions from JWT token
        List<String> authHeader = request.getHeaders().get(HttpHeaders.AUTHORIZATION);
        if (CollectionUtils.isEmpty(authHeader)) {
            return forbidden(exchange.getResponse(), "No authorization token");
        }

        String token = authHeader.getFirst().replace("Bearer ", "");

        try {
            Set<String> userPermissions = extractPermissionsFromToken(token);

            // Check if user has at least one required permission
            boolean hasPermission = userPermissions.stream().anyMatch(requiredPermissions::contains);

            if (!hasPermission) {
                log.warn("Permission denied for {} {}. Required: {}, User has: {}",
                        method, path, requiredPermissions, userPermissions);
                return forbidden(exchange.getResponse(),
                        "Insufficient permissions. Required: " + requiredPermissions);
            }

            // Add user info to request headers for downstream services
            ServerHttpRequest modifiedRequest = exchange.getRequest().mutate()
                    .header("X-User-Permissions", String.join(",", userPermissions))
                    .build();

            return chain.filter(exchange.mutate().request(modifiedRequest).build());

        } catch (Exception e) {
            log.error("Error checking permissions", e);
            return forbidden(exchange.getResponse(), "Authorization error");
        }
    }

    @Override
    public int getOrder() {
        return 0; // After AuthenticationFilter (-1)
    }

    private String findMatchingRoute(String method, String path) {
        // Remove /api/v1 prefix
        String cleanPath = path.replaceFirst("/api/v1", "");

        // Exact match first
        String exactKey = method + ":" + cleanPath;
        if (routePermissions.containsKey(exactKey)) {
            return exactKey;
        }

        // Pattern match with **
        return routePermissions.keySet().stream()
                .filter(key -> {
                    String[] parts = key.split(":");
                    if (parts.length != 2)
                        return false;
                    String keyMethod = parts[0];
                    String keyPattern = parts[1];

                    if (!keyMethod.equals(method))
                        return false;

                    // Convert ** to regex
                    String regex = keyPattern.replace("**", ".*");
                    return cleanPath.matches(regex);
                })
                .findFirst()
                .orElse(null);
    }

    private Set<String> extractPermissionsFromToken(String token) throws ParseException {
        SignedJWT signedJWT = SignedJWT.parse(token);
        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();

        // Get permissions from claims
        Object permissionsClaim = claims.getClaim("permissions");
        if (permissionsClaim instanceof List) {
            @SuppressWarnings("unchecked")
            List<String> permissionsList = (List<String>) permissionsClaim;
            return new HashSet<>(permissionsList);
        }

        // Fallback: parse from scope
        String scope = (String) claims.getClaim("scope");
        if (scope != null) {
            return Arrays.stream(scope.split(" "))
                    .filter(s -> !s.startsWith("ROLE_"))
                    .collect(Collectors.toSet());
        }

        return Collections.emptySet();
    }

    private Mono<Void> forbidden(ServerHttpResponse response, String message) {
        ApiResponse<?> apiResponse = ApiResponse.builder()
                .code(1403)
                .message(message)
                .build();

        try {
            String body = objectMapper.writeValueAsString(apiResponse);
            response.setStatusCode(HttpStatus.FORBIDDEN);
            response.getHeaders().add(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
            return response.writeWith(
                    Mono.just(response.bufferFactory().wrap(body.getBytes())));
        } catch (JsonProcessingException e) {
            log.error("Error writing response", e);
            throw new RuntimeException(e);
        }
    }
}
