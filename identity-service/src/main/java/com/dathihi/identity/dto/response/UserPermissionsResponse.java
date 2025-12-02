package com.dathihi.identity.dto.response;

import java.util.Set;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserPermissionsResponse {
    String userId;
    String username;
    Set<String> roles;
    Set<String> permissions;
}
