package com.dathihi.identity.service;

import java.util.HashSet;
import java.util.List;

import org.springframework.stereotype.Service;

import com.dathihi.identity.dto.request.RoleRequest;
import com.dathihi.identity.dto.response.RoleResponse;
import com.dathihi.identity.mapper.RoleMapper;
import com.dathihi.identity.repository.PermissionRepository;
import com.dathihi.identity.repository.RoleRepository;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class RoleService {
    RoleRepository roleRepository;
    PermissionRepository permissionRepository;
    RoleMapper roleMapper;

    public RoleResponse create(RoleRequest request) {
        var role = roleMapper.toRole(request);

        var permissions = permissionRepository.findAllById(request.getPermissions());
        role.setPermissions(new HashSet<>(permissions));

        role = roleRepository.save(role);
        return roleMapper.toRoleResponse(role);
    }

    public List<RoleResponse> getAll() {
        return roleRepository.findAll().stream().map(roleMapper::toRoleResponse).toList();
    }

    public void delete(String role) {
        roleRepository.deleteById(role);
    }

    public RoleResponse update(String roleName, RoleRequest request) {
        var role = roleRepository
                .findById(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        role.setDescription(request.getDescription());

        if (request.getPermissions() != null) {
            var permissions = permissionRepository.findAllById(request.getPermissions());
            role.setPermissions(new HashSet<>(permissions));
        }

        role = roleRepository.save(role);
        return roleMapper.toRoleResponse(role);
    }

    public RoleResponse addPermissions(String roleName, java.util.Set<String> permissionNames) {
        var role = roleRepository
                .findById(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        var permissions = permissionRepository.findAllById(permissionNames);
        role.getPermissions().addAll(permissions);

        role = roleRepository.save(role);
        return roleMapper.toRoleResponse(role);
    }

    public RoleResponse removePermission(String roleName, String permissionName) {
        var role = roleRepository
                .findById(roleName)
                .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));

        role.getPermissions().removeIf(p -> p.getName().equals(permissionName));

        role = roleRepository.save(role);
        return roleMapper.toRoleResponse(role);
    }
}
