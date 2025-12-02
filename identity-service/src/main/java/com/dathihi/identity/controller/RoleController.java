package com.dathihi.identity.controller;

import java.util.List;
import java.util.Set;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.dathihi.identity.dto.request.ApiResponse;
import com.dathihi.identity.dto.request.RoleRequest;
import com.dathihi.identity.dto.response.RoleResponse;
import com.dathihi.identity.service.RoleService;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/roles")
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
@Slf4j
public class RoleController {
    RoleService roleService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<RoleResponse> create(@RequestBody RoleRequest request) {
        return ApiResponse.<RoleResponse>builder()
                .result(roleService.create(request))
                .build();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<List<RoleResponse>> getAll() {
        return ApiResponse.<List<RoleResponse>>builder()
                .result(roleService.getAll())
                .build();
    }

    @PutMapping("/{roleName}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<RoleResponse> update(@PathVariable String roleName, @RequestBody RoleRequest request) {
        return ApiResponse.<RoleResponse>builder()
                .result(roleService.update(roleName, request))
                .build();
    }

    @DeleteMapping("/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<Void> delete(@PathVariable String role) {
        roleService.delete(role);
        return ApiResponse.<Void>builder().build();
    }

    @PostMapping("/{roleName}/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<RoleResponse> addPermissions(@PathVariable String roleName, @RequestBody Set<String> permissionNames) {
        return ApiResponse.<RoleResponse>builder()
                .result(roleService.addPermissions(roleName, permissionNames))
                .build();
    }

    @DeleteMapping("/{roleName}/permissions/{permissionName}")
    @PreAuthorize("hasRole('ADMIN')")
    ApiResponse<RoleResponse> removePermission(@PathVariable String roleName, @PathVariable String permissionName) {
        return ApiResponse.<RoleResponse>builder()
                .result(roleService.removePermission(roleName, permissionName))
                .build();
    }
}
