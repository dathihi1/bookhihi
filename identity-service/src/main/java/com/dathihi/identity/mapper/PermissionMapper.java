package com.dathihi.identity.mapper;

import org.mapstruct.Mapper;

import com.dathihi.identity.dto.request.PermissionRequest;
import com.dathihi.identity.dto.response.PermissionResponse;
import com.dathihi.identity.entity.Permission;

@Mapper(componentModel = "spring")
public interface PermissionMapper {
    Permission toPermission(PermissionRequest request);

    PermissionResponse toPermissionResponse(Permission permission);
}
