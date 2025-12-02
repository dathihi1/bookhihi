package com.dathihi.notification.config;

import com.dathihi.notification.service.WebSocketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
@RequiredArgsConstructor
@Slf4j
public class WebSocketInterceptor implements HandshakeInterceptor {

    private final JwtDecoder jwtDecoder;
    private final WebSocketService webSocketService;

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) throws Exception {

        log.debug("WebSocket handshake attempt from: {}", request.getRemoteAddress());

        try {
            // Extract JWT token from query parameter or header
            String token = extractToken(request);

            if (token == null || token.trim().isEmpty()) {
                log.warn("No token provided for WebSocket connection");
                response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
                return false;
            }

            // Validate JWT token
            Jwt jwt = jwtDecoder.decode(token);
            String userId = jwt.getSubject();

            if (userId == null || userId.trim().isEmpty()) {
                log.warn("Invalid token: no subject found");
                response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
                return false;
            }

            // Add user info to session attributes
            attributes.put("userId", userId);
            attributes.put("jwt", jwt);
            attributes.put("sessionId", generateSessionId());

            log.info("WebSocket handshake approved for user: {}", userId);
            return true;

        } catch (Exception e) {
            log.error("WebSocket handshake failed: {}", e.getMessage());
            response.setStatusCode(org.springframework.http.HttpStatus.UNAUTHORIZED);
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {

        if (exception == null) {
            log.debug("WebSocket handshake completed successfully");
        } else {
            log.error("WebSocket handshake completed with errors", exception);
        }
    }

    private String extractToken(ServerHttpRequest request) {
        // Try query parameter first
        String query = request.getURI().getQuery();
        if (query != null && query.contains("token=")) {
            String[] params = query.split("&");
            for (String param : params) {
                if (param.startsWith("token=")) {
                    return param.substring(6);
                }
            }
        }

        // Try Authorization header
        String authHeader = request.getHeaders().getFirst("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7);
        }

        return null;
    }

    private String generateSessionId() {
        return java.util.UUID.randomUUID().toString();
    }
}