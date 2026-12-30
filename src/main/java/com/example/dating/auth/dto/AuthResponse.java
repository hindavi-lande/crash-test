package com.example.dating.auth.dto;

import com.example.dating.user.dto.UserSummaryResponse;

public class AuthResponse {

    private final String token;
    private final String tokenType;
    private final long expiresInSeconds;
    private final UserSummaryResponse user;

    public AuthResponse(String token, String tokenType, long expiresInSeconds, UserSummaryResponse user) {
        this.token = token;
        this.tokenType = tokenType;
        this.expiresInSeconds = expiresInSeconds;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public long getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public UserSummaryResponse getUser() {
        return user;
    }
}
