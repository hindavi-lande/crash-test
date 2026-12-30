package com.example.dating.user.dto;

import com.example.dating.common.Gender;
import com.example.dating.common.NormalizationUtils;
import com.example.dating.profile.Profile;
import com.example.dating.user.User;

import java.util.List;

public class UserSummaryResponse {

    private final Long id;
    private final String displayName;
    private final Gender gender;
    private final Integer age;
    private final String city;
    private final List<String> interests;

    public UserSummaryResponse(Long id, String displayName, Gender gender, Integer age, String city,
                               List<String> interests) {
        this.id = id;
        this.displayName = displayName;
        this.gender = gender;
        this.age = age;
        this.city = city;
        this.interests = interests == null ? List.of() : List.copyOf(interests);
    }

    public static UserSummaryResponse fromProfile(Profile profile) {
        Long userId = profile.getUser() == null ? null : profile.getUser().getId();
        return new UserSummaryResponse(userId, profile.getDisplayName(), profile.getGender(), profile.getAge(),
                profile.getCity(), NormalizationUtils.toList(profile.getInterests()));
    }

    public static UserSummaryResponse fromUser(User user) {
        String fallbackName = user.getEmail() == null ? "User" : user.getEmail().split("@")[0];
        return new UserSummaryResponse(user.getId(), fallbackName, null, null, null, List.of());
    }

    public Long getId() {
        return id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Gender getGender() {
        return gender;
    }

    public Integer getAge() {
        return age;
    }

    public String getCity() {
        return city;
    }

    public List<String> getInterests() {
        return interests;
    }
}
