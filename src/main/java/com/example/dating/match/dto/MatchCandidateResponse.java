package com.example.dating.match.dto;

import com.example.dating.common.Gender;

import java.util.List;

public class MatchCandidateResponse {

    private final Long userId;
    private final String displayName;
    private final Gender gender;
    private final Integer age;
    private final String city;
    private final List<String> interests;
    private final double score;
    private final List<String> matchedCriteria;
    private final List<String> matchedInterests;

    public MatchCandidateResponse(Long userId, String displayName, Gender gender, Integer age, String city,
                                  List<String> interests, double score, List<String> matchedCriteria,
                                  List<String> matchedInterests) {
        this.userId = userId;
        this.displayName = displayName;
        this.gender = gender;
        this.age = age;
        this.city = city;
        this.interests = interests == null ? List.of() : List.copyOf(interests);
        this.score = score;
        this.matchedCriteria = matchedCriteria == null ? List.of() : List.copyOf(matchedCriteria);
        this.matchedInterests = matchedInterests == null ? List.of() : List.copyOf(matchedInterests);
    }

    public Long getUserId() {
        return userId;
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

    public double getScore() {
        return score;
    }

    public List<String> getMatchedCriteria() {
        return matchedCriteria;
    }

    public List<String> getMatchedInterests() {
        return matchedInterests;
    }
}
