package com.example.dating.profile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request payload for setting or replacing a profile photo.
 */
public record ProfilePhotoRequest(
        @NotNull @Positive Long profileId,
        @NotBlank
        @Size(max = 2048)
        @Pattern(regexp = "^https?://\\S+$", message = "profilePhoto must be an http(s) URL without whitespace")
        String profilePhoto) {
}
