package com.example.dating.preference;

import com.example.dating.common.ApiException;
import com.example.dating.common.NormalizationUtils;
import com.example.dating.preference.dto.MatchPreferenceRequest;
import com.example.dating.preference.dto.MatchPreferenceResponse;
import com.example.dating.security.CurrentUserService;
import com.example.dating.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PreferenceService {

    private final CurrentUserService currentUserService;
    private final MatchPreferenceRepository matchPreferenceRepository;

    public PreferenceService(CurrentUserService currentUserService,
                             MatchPreferenceRepository matchPreferenceRepository) {
        this.currentUserService = currentUserService;
        this.matchPreferenceRepository = matchPreferenceRepository;
    }

    @Transactional(readOnly = true)
    public MatchPreferenceResponse getPreferences(String callerEmail) {
        User user = currentUserService.requireActiveUser(callerEmail);
        MatchPreference preference = matchPreferenceRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .orElseThrow(() -> ApiException.notFound("No match preferences found for the current user"));
        return MatchPreferenceResponse.from(preference);
    }

    @Transactional
    public MatchPreferenceResponse upsertPreferences(String callerEmail, MatchPreferenceRequest request) {
        User user = currentUserService.requireActiveUser(callerEmail);
        if (request.getMinAge() != null && request.getMaxAge() != null
                && request.getMinAge() > request.getMaxAge()) {
            throw ApiException.badRequest("minAge must be less than or equal to maxAge");
        }

        MatchPreference preference = matchPreferenceRepository.findByUserId(user.getId())
                .orElseGet(() -> new MatchPreference(user));
        preference.setUser(user);
        preference.setDeletedAt(null);
        preference.setPreferredGender(request.getPreferredGender());
        preference.setMinAge(request.getMinAge());
        preference.setMaxAge(request.getMaxAge());
        preference.setPreferredCity(NormalizationUtils.clean(request.getPreferredCity()));
        preference.setPreferredInterests(NormalizationUtils.cleanInterests(request.getPreferredInterests()));

        MatchPreference saved = matchPreferenceRepository.save(preference);
        return MatchPreferenceResponse.from(saved);
    }
}
