package com.example.dating.common;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.util.Locale;

public enum Gender {
    MALE,
    FEMALE,
    OTHER;

    @JsonCreator
    public static Gender fromString(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if (normalized.isEmpty()) {
            return null;
        }
        for (Gender gender : values()) {
            if (gender.name().equals(normalized)) {
                return gender;
            }
        }
        throw new IllegalArgumentException("Unsupported gender: " + value);
    }
}
