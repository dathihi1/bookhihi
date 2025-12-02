package com.dathihi.identity.mapper;

import org.mapstruct.Mapper;

import com.dathihi.identity.dto.request.ProfileCreationRequest;
import com.dathihi.identity.dto.request.UserCreationRequest;

@Mapper(componentModel = "spring")
public interface ProfileMapper {
    ProfileCreationRequest toProfileCreationRequest(UserCreationRequest request);
}
