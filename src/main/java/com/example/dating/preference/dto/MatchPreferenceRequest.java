package com.example.dating.preference.dto;

import com.example.dating.common.Gender;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.util.List;

public class MatchPreferenceRequest {

    private Gender preferredGender;

    @Min(value = 18, message = "minAge must be at least 18")
    @Max(value = 120, message = "minAge must be at most 120")
    private Integer minAge;

    @Min(value = 18, message = "maxAge must be at least 18")
    @Max(value = 120, message = "maxAge must be at most 120")
    private Integer maxAge;

    @Size(max = 100, message = "preferredCity must be at most 100 characters")
    private String preferredCity;

    @Size(max = 50, message = "At most 50 preferred interests are allowed")
    private List<@Size(max = 50, message = "Each interest must be at most 50 characters") String> preferredInterests;

    @AssertTrue(message = "minAge must be less than or equal to maxAge")
    public boolean isAgeRangeValid() {
        return minAge == null || maxAge == null || minAge <= maxAge;
    }

    @AssertTrue(message = "At least one preference criterion must be provided")
    public boolean isAtLeastOneCriterionPresent() {
        return preferredGender != null
                || minAge != null
                || maxAge != null
                || (preferredCity != null && !preferredCity.isBlank())
                || (preferredInterests != null && !preferredInterests.isEmpty());
    }

    public Gender getPreferredGender() {
        return preferredGender;
    }

    public void setPreferredGender(Gender preferredGender) {
        this.preferredGender = preferredGender;
    }

    public Integer getMinAge() {
        return minAge;
    }

    public void setMinAge(Integer minAge) {
        this.minAge = minAge;
    }

    public Integer getMaxAge() {
        return maxAge;
    }

    public void setMaxAge(Integer maxAge) {
        this.maxAge = maxAge;
    }

    public String getPreferredCity() {
        return preferredCity;
    }

    public void setPreferredCity(String preferredCity) {
        this.preferredCity = preferredCity;
    }

    public List<String> getPreferredInterests() {
        return preferredInterests;
    }

    public void setPreferredInterests(List<String> preferredInterests) {
        this.preferredInterests = preferredInterests;
    }
}
