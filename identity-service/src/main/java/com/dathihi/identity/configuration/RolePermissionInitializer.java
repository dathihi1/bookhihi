package com.dathihi.identity.configuration;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.dathihi.identity.constant.PredefinedPermission;
import com.dathihi.identity.entity.Permission;
import com.dathihi.identity.entity.Role;
import com.dathihi.identity.repository.PermissionRepository;
import com.dathihi.identity.repository.RoleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class RolePermissionInitializer {
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    @Bean
    ApplicationRunner init() {
        return args -> {
            if (permissionRepository.count() == 0) {
                // Create all predefined permissions
                List<Permission> permissions = Arrays.stream(PredefinedPermission.values())
                        .map(p -> Permission.builder()
                                .name(p.getName())
                                .description(p.getDescription())
                                .build())
                        .toList();

                permissionRepository.saveAll(permissions);
                log.info("Initialized {} permissions", permissions.size());

                // ADMIN role - all permissions
                Role adminRole = Role.builder()
                        .name("ADMIN")
                        .description("Administrator with full access")
                        .permissions(new HashSet<>(permissions))
                        .build();

                // USER role - basic read permissions + create comments
                Set<Permission> userPermissions = permissions.stream()
                        .filter(p -> p.getName().endsWith("_READ")
                                || p.getName().equals("COMMENT_CREATE")
                                || p.getName().equals("COMMENT_UPDATE")
                                || p.getName().equals("COMMENT_DELETE"))
                        .collect(Collectors.toSet());

                Role userRole = Role.builder()
                        .name("USER")
                        .description("Regular user with basic permissions")
                        .permissions(userPermissions)
                        .build();

                // AUTHOR role - create/update books and chapters
                Set<Permission> authorPermissions = permissions.stream()
                        .filter(p -> p.getName().startsWith("BOOK_")
                                || p.getName().startsWith("CHAPTER_")
                                || p.getName().endsWith("_READ")
                                || p.getName().equals("COMMENT_CREATE")
                                || p.getName().equals("COMMENT_UPDATE")
                                || p.getName().equals("COMMENT_DELETE"))
                        .collect(Collectors.toSet());

                Role authorRole = Role.builder()
                        .name("AUTHOR")
                        .description("Content author who can create books and chapters")
                        .permissions(authorPermissions)
                        .build();

                // MODERATOR role - moderate comments + user permissions
                Set<Permission> moderatorPermissions = new HashSet<>(userPermissions);
                permissions.stream()
                        .filter(p -> p.getName().equals("COMMENT_MODERATE"))
                        .findFirst()
                        .ifPresent(moderatorPermissions::add);

                Role moderatorRole = Role.builder()
                        .name("MODERATOR")
                        .description("Comment moderator")
                        .permissions(moderatorPermissions)
                        .build();

                roleRepository.saveAll(List.of(adminRole, userRole, authorRole, moderatorRole));
                log.info("Initialized 4 roles: ADMIN, USER, AUTHOR, MODERATOR");
            } else {
                log.info("Roles and permissions already initialized");
            }
        };
    }
}
