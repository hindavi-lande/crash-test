package com.example.dating.profile;

/**
 * Thrown when a profile cannot be found for the requested identifier.
 */
public class ProfileNotFoundException extends RuntimeException {

    public ProfileNotFoundException(Long profileId) {
        super("Profile not found: " + profileId);
    }
}
