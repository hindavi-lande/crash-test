package com.example.dating.profile.dto;

import com.example.dating.profile.UserProfile;

import java.time.Instant;

/**
 * Response payload describing the profile photo state of a profile.
 */
public record ProfilePhotoResponse(
        Long id,
        String displayName,
        String profilePhoto,
        Instant updatedAt) {

    public static ProfilePhotoResponse from(UserProfile profile) {
        return new ProfilePhotoResponse(
                profile.getId(),
                profile.getDisplayName(),
                profile.getProfilePhoto(),
                profile.getUpdatedAt());
    }
}
