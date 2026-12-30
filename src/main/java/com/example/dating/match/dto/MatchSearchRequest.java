package com.example.dating.match.dto;

import com.example.dating.common.Gender;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public class MatchSearchRequest {

    @Min(value = 18, message = "minAge must be at least 18")
    @Max(value = 120, message = "minAge must be at most 120")
    private Integer minAge;

    @Min(value = 18, message = "maxAge must be at least 18")
    @Max(value = 120, message = "maxAge must be at most 120")
    private Integer maxAge;

    private Gender gender;

    @Size(max = 100, message = "city must be at most 100 characters")
    private String city;

    @Size(max = 50, message = "interest must be at most 50 characters")
    private String interest;

    @Min(value = 0, message = "page must be at least 0")
    private int page = 0;

    @Min(value = 1, message = "size must be at least 1")
    @Max(value = 100, message = "size must be at most 100")
    private int size = 20;

    @AssertTrue(message = "minAge must be less than or equal to maxAge")
    public boolean isAgeRangeValid() {
        return minAge == null || maxAge == null || minAge <= maxAge;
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

    public Gender getGender() {
        return gender;
    }

    public void setGender(Gender gender) {
        this.gender = gender;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getInterest() {
        return interest;
    }

    public void setInterest(String interest) {
        this.interest = interest;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
