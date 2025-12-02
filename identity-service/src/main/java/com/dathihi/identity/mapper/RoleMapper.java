package com.dathihi.identity.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.dathihi.identity.dto.request.RoleRequest;
import com.dathihi.identity.dto.response.RoleResponse;
import com.dathihi.identity.entity.Role;

@Mapper(componentModel = "spring")
public interface RoleMapper {
    @Mapping(target = "permissions", ignore = true)
    Role toRole(RoleRequest request);

    RoleResponse toRoleResponse(Role role);
}
