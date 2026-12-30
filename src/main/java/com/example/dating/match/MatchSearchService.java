package com.example.dating.match;

import com.example.dating.common.ApiException;
import com.example.dating.common.Gender;
import com.example.dating.common.NormalizationUtils;
import com.example.dating.common.PageResponse;
import com.example.dating.match.dto.MatchCandidateResponse;
import com.example.dating.match.dto.MatchSearchRequest;
import com.example.dating.preference.MatchPreference;
import com.example.dating.preference.MatchPreferenceRepository;
import com.example.dating.profile.Profile;
import com.example.dating.profile.ProfileRepository;
import com.example.dating.security.CurrentUserService;
import com.example.dating.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class MatchSearchService {

    private static final double AGE_WEIGHT = 0.3;
    private static final double INTEREST_WEIGHT = 0.5;
    private static final double CITY_WEIGHT = 0.2;

    private final CurrentUserService currentUserService;
    private final MatchPreferenceRepository matchPreferenceRepository;
    private final ProfileRepository profileRepository;

    public MatchSearchService(CurrentUserService currentUserService,
                              MatchPreferenceRepository matchPreferenceRepository,
                              ProfileRepository profileRepository) {
        this.currentUserService = currentUserService;
        this.matchPreferenceRepository = matchPreferenceRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<MatchCandidateResponse> search(String callerEmail, MatchSearchRequest request) {
        User caller = currentUserService.requireActiveUser(callerEmail);
        MatchPreference preference = matchPreferenceRepository.findByUserIdAndDeletedAtIsNull(caller.getId())
                .orElse(null);

        EffectiveCriteria criteria = buildCriteria(preference, request);
        List<Profile> candidates = profileRepository.findActiveProfilesExcludingUser(caller.getId());
        List<MatchCandidateResponse> ranked = rankCandidates(candidates, criteria, caller.getId());
        return PageResponse.of(ranked, request.getPage(), request.getSize());
    }

    public List<MatchCandidateResponse> rankCandidates(List<Profile> candidates, MatchPreference preference,
                                                       MatchSearchRequest request, Long callerUserId) {
        EffectiveCriteria criteria = buildCriteria(preference, request);
        return rankCandidates(candidates, criteria, callerUserId);
    }

    private List<MatchCandidateResponse> rankCandidates(List<Profile> candidates, EffectiveCriteria criteria,
                                                        Long callerUserId) {
        List<MatchCandidateResponse> results = new ArrayList<>();
        if (candidates == null) {
            return results;
        }

        for (Profile profile : candidates) {
            if (profile == null || profile.getUser() == null) {
                continue;
            }
            Long candidateId = profile.getUser().getId();
            if (candidateId == null || candidateId.equals(callerUserId)) {
                continue;
            }
            if (profile.getDeletedAt() != null || !profile.getUser().isActive()) {
                continue;
            }

            if (criteria.preferredGender != null && profile.getGender() != criteria.preferredGender) {
                continue;
            }

            boolean ageActive = criteria.minAge != null || criteria.maxAge != null;
            Integer age = profile.getAge();
            if (ageActive) {
                if (age == null) {
                    continue;
                }
                if (criteria.minAge != null && age < criteria.minAge) {
                    continue;
                }
                if (criteria.maxAge != null && age > criteria.maxAge) {
                    continue;
                }
            }

            Set<String> candidateInterests = normalizeInterests(profile.getInterests());
            if (criteria.requiredInterest != null && !candidateInterests.contains(criteria.requiredInterest)) {
                continue;
            }

            List<String> matchedCriteria = new ArrayList<>();
            if (criteria.preferredGender != null) {
                matchedCriteria.add("GENDER");
            }
            if (ageActive) {
                matchedCriteria.add("AGE_RANGE");
            }
            if (criteria.requiredInterest != null) {
                matchedCriteria.add("INTEREST_FILTER:" + criteria.desiredInterests.get(criteria.requiredInterest));
            }

            double weightedSum = 0.0;
            double totalWeight = 0.0;

            if (ageActive) {
                int lower = criteria.minAge != null ? criteria.minAge : 18;
                int upper = criteria.maxAge != null ? criteria.maxAge : 120;
                if (upper < lower) {
                    upper = lower;
                }
                double ageScore;
                if (upper == lower) {
                    ageScore = age == lower ? 1.0 : 0.0;
                } else {
                    double midpoint = (lower + upper) / 2.0;
                    double halfRange = (upper - lower) / 2.0;
                    ageScore = clamp(1.0 - Math.abs(age - midpoint) / halfRange);
                }
                weightedSum += ageScore * AGE_WEIGHT;
                totalWeight += AGE_WEIGHT;
            }

            List<String> matchedInterests = new ArrayList<>();
            if (!criteria.desiredInterests.isEmpty()) {
                for (Map.Entry<String, String> entry : criteria.desiredInterests.entrySet()) {
                    if (candidateInterests.contains(entry.getKey())) {
                        matchedInterests.add(entry.getValue());
                    }
                }
                double interestScore = matchedInterests.size() / (double) criteria.desiredInterests.size();
                weightedSum += interestScore * INTEREST_WEIGHT;
                totalWeight += INTEREST_WEIGHT;
                for (String matchedInterest : matchedInterests) {
                    matchedCriteria.add("INTEREST:" + matchedInterest);
                }
            }

            if (criteria.preferredCity != null) {
                boolean cityMatch = profile.getCity() != null
                        && profile.getCity().trim().equalsIgnoreCase(criteria.preferredCity);
                weightedSum += (cityMatch ? 1.0 : 0.0) * CITY_WEIGHT;
                totalWeight += CITY_WEIGHT;
                if (cityMatch) {
                    matchedCriteria.add("CITY");
                }
            }

            double score = totalWeight == 0.0 ? 0.0 : weightedSum / totalWeight;
            score = Math.round(clamp(score) * 10_000.0) / 10_000.0;

            results.add(new MatchCandidateResponse(candidateId, profile.getDisplayName(), profile.getGender(),
                    profile.getAge(), profile.getCity(), NormalizationUtils.toList(profile.getInterests()),
                    score, matchedCriteria, matchedInterests));
        }

        results.sort(Comparator.comparingDouble(MatchCandidateResponse::getScore).reversed()
                .thenComparing(candidate -> candidate.getUserId() == null
                        ? Long.MAX_VALUE : candidate.getUserId()));
        return results;
    }

    private EffectiveCriteria buildCriteria(MatchPreference preference, MatchSearchRequest request) {
        MatchSearchRequest safeRequest = request == null ? new MatchSearchRequest() : request;

        Gender preferredGender = safeRequest.getGender();
        if (preferredGender == null && preference != null) {
            preferredGender = preference.getPreferredGender();
        }

        Integer minAge = safeRequest.getMinAge();
        if (minAge == null && preference != null) {
            minAge = preference.getMinAge();
        }

        Integer maxAge = safeRequest.getMaxAge();
        if (maxAge == null && preference != null) {
            maxAge = preference.getMaxAge();
        }

        if (minAge != null && maxAge != null && minAge > maxAge) {
            throw ApiException.badRequest("minAge must be less than or equal to maxAge");
        }

        String city = NormalizationUtils.clean(safeRequest.getCity());
        if (city == null && preference != null) {
            city = NormalizationUtils.clean(preference.getPreferredCity());
        }

        LinkedHashMap<String, String> desiredInterests = new LinkedHashMap<>();
        if (preference != null && preference.getPreferredInterests() != null) {
            for (String interest : NormalizationUtils.cleanInterests(preference.getPreferredInterests())) {
                desiredInterests.putIfAbsent(interest.toLowerCase(Locale.ROOT), interest);
            }
        }
        String requestedInterest = NormalizationUtils.clean(safeRequest.getInterest());
        if (requestedInterest != null) {
            desiredInterests.putIfAbsent(requestedInterest.toLowerCase(Locale.ROOT), requestedInterest);
        }

        String requiredInterest = requestedInterest == null ? null : requestedInterest.toLowerCase(Locale.ROOT);

        EffectiveCriteria criteria = new EffectiveCriteria();
        criteria.preferredGender = preferredGender;
        criteria.minAge = minAge;
        criteria.maxAge = maxAge;
        criteria.preferredCity = city;
        criteria.desiredInterests = desiredInterests;
        criteria.requiredInterest = requiredInterest;

        boolean hasAny = preferredGender != null
                || minAge != null
                || maxAge != null
                || city != null
                || !desiredInterests.isEmpty()
                || requiredInterest != null;
        if (!hasAny) {
            throw ApiException.badRequest("No match preferences found and no search filters supplied");
        }
        return criteria;
    }

    private Set<String> normalizeInterests(Collection<String> interests) {
        Set<String> normalized = new LinkedHashSet<>();
        if (interests == null) {
            return normalized;
        }
        for (String interest : interests) {
            String cleaned = NormalizationUtils.clean(interest);
            if (cleaned != null) {
                normalized.add(cleaned.toLowerCase(Locale.ROOT));
            }
        }
        return normalized;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static class EffectiveCriteria {
        private Gender preferredGender;
        private Integer minAge;
        private Integer maxAge;
        private String preferredCity;
        private LinkedHashMap<String, String> desiredInterests = new LinkedHashMap<>();
        private String requiredInterest;
    }
}
