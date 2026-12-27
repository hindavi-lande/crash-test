package com.example.dating.profile;

import com.example.dating.profile.dto.ProfilePhotoRequest;
import com.example.dating.profile.dto.ProfilePhotoResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserProfileRepository userProfileRepository;

    public ProfileService(UserProfileRepository userProfileRepository) {
        this.userProfileRepository = userProfileRepository;
    }

    /**
     * Sets or replaces the profile photo of an existing profile.
     */
    @Transactional
    public ProfilePhotoResponse updateProfilePhoto(ProfilePhotoRequest request) {
        UserProfile profile = userProfileRepository.findById(request.profileId())
                .orElseThrow(() -> new ProfileNotFoundException(request.profileId()));
        profile.setProfilePhoto(request.profilePhoto().trim());
        UserProfile saved = userProfileRepository.save(profile);
        return ProfilePhotoResponse.from(saved);
    }

    /**
     * Reads a profile by id.
     */
    @Transactional(readOnly = true)
    public ProfilePhotoResponse getProfile(Long id) {
        UserProfile profile = userProfileRepository.findById(id)
                .orElseThrow(() -> new ProfileNotFoundException(id));
        return ProfilePhotoResponse.from(profile);
    }

    /**
     * Creates a profile. Intended for seeding profiles in tests and callers
     * until registration is implemented.
     */
    @Transactional
    public ProfilePhotoResponse createProfile(String displayName) {
        UserProfile profile = new UserProfile(displayName);
        return ProfilePhotoResponse.from(userProfileRepository.save(profile));
    }
}
