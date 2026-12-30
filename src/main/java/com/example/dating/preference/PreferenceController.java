package com.example.dating.preference;

import com.example.dating.preference.dto.MatchPreferenceRequest;
import com.example.dating.preference.dto.MatchPreferenceResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/preferences")
public class PreferenceController {

    private final PreferenceService preferenceService;

    public PreferenceController(PreferenceService preferenceService) {
        this.preferenceService = preferenceService;
    }

    @GetMapping
    public MatchPreferenceResponse getPreferences(Authentication authentication) {
        return preferenceService.getPreferences(authentication.getName());
    }

    @PutMapping
    public MatchPreferenceResponse upsertPreferences(Authentication authentication,
                                                     @Valid @RequestBody MatchPreferenceRequest request) {
        return preferenceService.upsertPreferences(authentication.getName(), request);
    }
}
