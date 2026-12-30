package com.example.dating.preference.dto;

import com.example.dating.common.Gender;
import com.example.dating.common.NormalizationUtils;
import com.example.dating.preference.MatchPreference;

import java.time.Instant;
import java.util.List;

public class MatchPreferenceResponse {

    private final Long id;
    private final Gender preferredGender;
    private final Integer minAge;
    private final Integer maxAge;
    private final String preferredCity;
    private final List<String> preferredInterests;
    private final Instant updatedAt;

    public MatchPreferenceResponse(Long id, Gender preferredGender, Integer minAge, Integer maxAge,
                                   String preferredCity, List<String> preferredInterests, Instant updatedAt) {
        this.id = id;
        this.preferredGender = preferredGender;
        this.minAge = minAge;
        this.maxAge = maxAge;
        this.preferredCity = preferredCity;
        this.preferredInterests = preferredInterests == null ? List.of() : List.copyOf(preferredInterests);
        this.updatedAt = updatedAt;
    }

    public static MatchPreferenceResponse from(MatchPreference preference) {
        return new MatchPreferenceResponse(preference.getId(), preference.getPreferredGender(),
                preference.getMinAge(), preference.getMaxAge(), preference.getPreferredCity(),
                NormalizationUtils.toList(preference.getPreferredInterests()), preference.getUpdatedAt());
    }

    public Long getId() {
        return id;
    }

    public Gender getPreferredGender() {
        return preferredGender;
    }

    public Integer getMinAge() {
        return minAge;
    }

    public Integer getMaxAge() {
        return maxAge;
    }

    public String getPreferredCity() {
        return preferredCity;
    }

    public List<String> getPreferredInterests() {
        return preferredInterests;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
