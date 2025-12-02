package com.dathihi.identity.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.dathihi.identity.dto.request.UserCreationRequest;
import com.dathihi.identity.dto.request.UserUpdateRequest;
import com.dathihi.identity.dto.response.UserResponse;
import com.dathihi.identity.entity.User;

@Mapper(componentModel = "spring")
public interface UserMapper {
    User toUser(UserCreationRequest request);

    UserResponse toUserResponse(User user);

    @Mapping(target = "roles", ignore = true)
    void updateUser(@MappingTarget User user, UserUpdateRequest request);
}
