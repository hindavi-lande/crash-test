package com.example.dating.user;

import com.example.dating.common.ApiException;
import com.example.dating.common.PageResponse;
import com.example.dating.profile.Profile;
import com.example.dating.profile.ProfileRepository;
import com.example.dating.security.CurrentUserService;
import com.example.dating.user.dto.UserSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class UserService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final Map<String, String> SORTABLE_PROPERTIES = Map.ofEntries(
            Map.entry("id", "id"),
            Map.entry("displayname", "displayName"),
            Map.entry("display_name", "displayName"),
            Map.entry("age", "age"),
            Map.entry("city", "city"),
            Map.entry("gender", "gender"),
            Map.entry("createdat", "createdAt"),
            Map.entry("created_at", "createdAt"),
            Map.entry("updatedat", "updatedAt"),
            Map.entry("updated_at", "updatedAt")
    );

    private final CurrentUserService currentUserService;
    private final ProfileRepository profileRepository;

    public UserService(CurrentUserService currentUserService, ProfileRepository profileRepository) {
        this.currentUserService = currentUserService;
        this.profileRepository = profileRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> listUsers(String callerEmail, int page, int size, String sort) {
        User caller = currentUserService.requireActiveUser(callerEmail);
        if (page < 0) {
            throw ApiException.badRequest("page must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw ApiException.badRequest("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        Page<Profile> profiles = profileRepository.findActiveProfilesExcludingUser(caller.getId(), pageable);
        List<UserSummaryResponse> items = profiles.getContent().stream()
                .map(UserSummaryResponse::fromProfile)
                .toList();
        return new PageResponse<>(items, profiles.getNumber(), profiles.getSize(),
                profiles.getTotalElements(), profiles.getTotalPages());
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.ASC, "id");
        }
        String[] parts = sort.trim().split(",");
        if (parts.length > 2) {
            throw ApiException.badRequest("sort must be formatted as property,direction");
        }
        String requestedProperty = parts[0].trim().toLowerCase(Locale.ROOT);
        String property = SORTABLE_PROPERTIES.get(requestedProperty);
        if (property == null) {
            throw ApiException.badRequest("Unsupported sort property: " + parts[0].trim());
        }
        Sort.Direction direction = Sort.Direction.ASC;
        if (parts.length == 2) {
            String requestedDirection = parts[1].trim().toLowerCase(Locale.ROOT);
            if ("desc".equals(requestedDirection)) {
                direction = Sort.Direction.DESC;
            } else if (!"asc".equals(requestedDirection)) {
                throw ApiException.badRequest("sort direction must be asc or desc");
            }
        }
        return Sort.by(direction, property);
    }
}
