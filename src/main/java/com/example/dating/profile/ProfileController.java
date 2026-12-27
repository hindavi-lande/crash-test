package com.example.dating.profile;

import com.example.dating.profile.dto.ProfilePhotoRequest;
import com.example.dating.profile.dto.ProfilePhotoResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @PutMapping("/photo")
    public ResponseEntity<ProfilePhotoResponse> updateProfilePhoto(
            @Valid @RequestBody ProfilePhotoRequest request) {
        return ResponseEntity.ok(profileService.updateProfilePhoto(request));
    }

    @PostMapping("/photo")
    public ResponseEntity<ProfilePhotoResponse> updateProfilePhotoPost(
            @Valid @RequestBody ProfilePhotoRequest request) {
        return ResponseEntity.ok(profileService.updateProfilePhoto(request));
    }
}
