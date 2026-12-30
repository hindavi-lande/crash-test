package com.example.dating.match;

import com.example.dating.common.ApiException;
import com.example.dating.common.Gender;
import com.example.dating.match.dto.MatchCandidateResponse;
import com.example.dating.match.dto.MatchSearchRequest;
import com.example.dating.preference.MatchPreference;
import com.example.dating.profile.Profile;
import com.example.dating.user.User;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchSearchServiceTest {

    private final MatchSearchService service = new MatchSearchService(null, null, null);

    @Test
    void filtersHardConstraintsExcludesSelfAndRanksByScore() {
        Long callerId = 1L;
        MatchPreference preference = preference(Gender.FEMALE, 25, 35, "Pune",
                Set.of("music", "hiking", "travel"));

        Profile self = profile(callerId, "Caller", Gender.FEMALE, 30, "Pune",
                Set.of("music", "hiking", "travel"));
        Profile perfect = profile(2L, "Perfect", Gender.FEMALE, 30, "Pune",
                Set.of("music", "hiking", "travel"));
        Profile partial = profile(3L, "Partial", Gender.FEMALE, 30, "Mumbai",
                Set.of("music"));
        Profile wrongGender = profile(4L, "WrongGender", Gender.MALE, 30, "Pune",
                Set.of("music", "hiking", "travel"));
        Profile tooOld = profile(5L, "TooOld", Gender.FEMALE, 45, "Pune",
                Set.of("music", "hiking", "travel"));
        Profile deleted = profile(6L, "Deleted", Gender.FEMALE, 30, "Pune",
                Set.of("music", "hiking", "travel"));
        deleted.setDeletedAt(Instant.now());

        List<MatchCandidateResponse> results = service.rankCandidates(
                List.of(self, partial, wrongGender, tooOld, deleted, perfect),
                preference, new MatchSearchRequest(), callerId);

        assertEquals(2, results.size());
        assertEquals(2L, results.get(0).getUserId());
        assertEquals(3L, results.get(1).getUserId());
        assertTrue(results.get(0).getScore() > results.get(1).getScore());
        assertEquals(1.0, results.get(0).getScore(), 0.0001);
        assertTrue(results.get(0).getMatchedCriteria().contains("GENDER"));
        assertTrue(results.get(0).getMatchedCriteria().contains("AGE_RANGE"));
        assertTrue(results.get(0).getMatchedCriteria().contains("CITY"));
        assertTrue(results.get(0).getMatchedCriteria().contains("INTEREST:music"));
        assertEquals(3, results.get(0).getMatchedInterests().size());
        assertEquals(1, results.get(1).getMatchedInterests().size());
        assertFalse(results.stream().anyMatch(candidate -> candidate.getUserId().equals(callerId)));
    }

    @Test
    void requestFiltersOverrideAndSupplementPreferences() {
        MatchPreference preference = preference(Gender.FEMALE, 25, 35, "Pune",
                Set.of("music", "hiking"));
        MatchSearchRequest request = new MatchSearchRequest();
        request.setGender(Gender.FEMALE);
        request.setMinAge(28);
        request.setMaxAge(30);
        request.setCity("Pune");
        request.setInterest("hiking");

        Profile matching = profile(2L, "Matching", Gender.FEMALE, 30, "Pune",
                Set.of("music", "hiking"));
        Profile noHiking = profile(3L, "NoHiking", Gender.FEMALE, 29, "Pune",
                Set.of("music"));
        Profile tooYoung = profile(4L, "TooYoung", Gender.FEMALE, 27, "Pune",
                Set.of("music", "hiking"));
        Profile wrongGender = profile(5L, "WrongGender", Gender.MALE, 29, "Pune",
                Set.of("music", "hiking"));

        List<MatchCandidateResponse> results = service.rankCandidates(
                List.of(noHiking, tooYoung, wrongGender, matching), preference, request, 1L);

        assertEquals(1, results.size());
        assertEquals(2L, results.get(0).getUserId());
        assertTrue(results.get(0).getMatchedCriteria().contains("INTEREST_FILTER:hiking"));
    }

    @Test
    void equalScoresUseUserIdAsDeterministicTieBreaker() {
        MatchPreference preference = preference(Gender.FEMALE, 25, 35, "Pune", Set.of("music"));
        Profile second = profile(9L, "Nine", Gender.FEMALE, 30, "Pune", Set.of("music"));
        Profile first = profile(4L, "Four", Gender.FEMALE, 30, "Pune", Set.of("music"));

        List<MatchCandidateResponse> results = service.rankCandidates(
                List.of(second, first), preference, new MatchSearchRequest(), 1L);

        assertEquals(List.of(4L, 9L), results.stream().map(MatchCandidateResponse::getUserId).toList());
        assertEquals(results.get(0).getScore(), results.get(1).getScore(), 0.0001);
    }

    @Test
    void rejectsSearchWithoutAnyCriteria() {
        ApiException exception = assertThrows(ApiException.class,
                () -> service.rankCandidates(List.of(), null, new MatchSearchRequest(), 1L));
        assertEquals(400, exception.getStatus().value());
    }

    private MatchPreference preference(Gender gender, Integer minAge, Integer maxAge, String city,
                                       Set<String> interests) {
        MatchPreference preference = new MatchPreference();
        preference.setPreferredGender(gender);
        preference.setMinAge(minAge);
        preference.setMaxAge(maxAge);
        preference.setPreferredCity(city);
        preference.setPreferredInterests(new LinkedHashSet<>(interests));
        return preference;
    }

    private Profile profile(Long userId, String displayName, Gender gender, Integer age, String city,
                            Set<String> interests) {
        User user = new User();
        user.setId(userId);
        user.setEmail("user" + userId + "@example.com");
        user.setPasswordHash("hash");
        Profile profile = new Profile(user, displayName);
        profile.setGender(gender);
        profile.setAge(age);
        profile.setCity(city);
        profile.setInterests(new LinkedHashSet<>(interests));
        return profile;
    }
}
