package com.dathihi.profile.mapper;

import org.mapstruct.Mapper;

import com.dathihi.profile.dto.request.ProfileCreationRequest;
import com.dathihi.profile.dto.response.UserProfileResponse;
import com.dathihi.profile.entity.UserProfile;

@Mapper(componentModel = "spring")
public interface UserProfileMapper {
    UserProfile toUserProfile(ProfileCreationRequest request);

    UserProfileResponse toUserProfileReponse(UserProfile entity);
}
