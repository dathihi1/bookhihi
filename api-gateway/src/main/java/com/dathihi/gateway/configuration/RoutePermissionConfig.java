package com.dathihi.gateway.configuration;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoutePermissionConfig {

    @Bean
    public Map<String, Set<String>> routePermissions() {
        Map<String, Set<String>> permissions = new HashMap<>();

        // Book service
        permissions.put("POST:/book/books", Set.of("BOOK_CREATE"));
        permissions.put("PUT:/book/books/**", Set.of("BOOK_UPDATE"));
        permissions.put("DELETE:/book/books/**", Set.of("BOOK_DELETE"));
        // GET /book/books** is public (no permission required)

        // Chapter service
        permissions.put("POST:/chapter/chapters", Set.of("CHAPTER_CREATE"));
        permissions.put("PUT:/chapter/chapters/**", Set.of("CHAPTER_UPDATE"));
        permissions.put("DELETE:/chapter/chapters/**", Set.of("CHAPTER_DELETE"));
        // GET /chapter/chapters** is public (no permission required)

        // Comment service
        permissions.put("POST:/comment/comments", Set.of("COMMENT_CREATE"));
        permissions.put("PUT:/comment/comments/**", Set.of("COMMENT_UPDATE"));
        permissions.put("DELETE:/comment/comments/**", Set.of("COMMENT_DELETE"));
        // GET /comment/comments** is public (no permission required)

        // Role management endpoints (admin only)
        permissions.put("POST:/identity/roles", Set.of("ROLE_CREATE"));
        permissions.put("PUT:/identity/roles/**", Set.of("ROLE_UPDATE"));
        permissions.put("DELETE:/identity/roles/**", Set.of("ROLE_DELETE"));
        permissions.put("GET:/identity/roles", Set.of("ROLE_READ"));

        // Permission management endpoints (admin only)
        permissions.put("POST:/identity/permissions", Set.of("PERMISSION_MANAGE"));
        permissions.put("DELETE:/identity/permissions/**", Set.of("PERMISSION_MANAGE"));

        // User management endpoints
        permissions.put("DELETE:/identity/users/**", Set.of("USER_DELETE"));
        permissions.put("PUT:/identity/users/**", Set.of("USER_UPDATE"));
        permissions.put("GET:/identity/users", Set.of("USER_READ"));
        // Note: /identity/users/my-info and /identity/users/my-permissions are excluded 
        // because they are user's own data (requires only authentication, not specific permissions)

        return permissions;
    }
}
