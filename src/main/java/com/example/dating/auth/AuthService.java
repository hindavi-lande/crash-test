package com.example.dating.auth;

import com.example.dating.auth.dto.AuthResponse;
import com.example.dating.auth.dto.LoginRequest;
import com.example.dating.auth.dto.RegisterRequest;
import com.example.dating.common.ApiException;
import com.example.dating.common.NormalizationUtils;
import com.example.dating.profile.Profile;
import com.example.dating.profile.ProfileRepository;
import com.example.dating.security.JwtService;
import com.example.dating.user.User;
import com.example.dating.user.UserRepository;
import com.example.dating.user.dto.UserSummaryResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, ProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = NormalizationUtils.normalizeEmail(request.getEmail());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }

        User user = new User(email, passwordEncoder.encode(request.getPassword()), Set.of("USER"));
        user = userRepository.save(user);

        String displayName = NormalizationUtils.clean(request.getDisplayName());
        if (displayName == null) {
            displayName = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        }

        Profile profile = new Profile(user, displayName);
        profile.setGender(request.getGender());
        profile.setAge(request.getAge());
        profile.setCity(NormalizationUtils.clean(request.getCity()));
        profile.setInterests(NormalizationUtils.cleanInterests(request.getInterests()));
        profile = profileRepository.save(profile);

        return buildResponse(user, UserSummaryResponse.fromProfile(profile));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = NormalizationUtils.normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw ApiException.unauthorized("Invalid email or password");
        }

        UserSummaryResponse summary = profileRepository.findByUserIdAndDeletedAtIsNull(user.getId())
                .map(UserSummaryResponse::fromProfile)
                .orElseGet(() -> UserSummaryResponse.fromUser(user));
        return buildResponse(user, summary);
    }

    private AuthResponse buildResponse(User user, UserSummaryResponse summary) {
        String token = jwtService.generateToken(user.getEmail());
        return new AuthResponse(token, "Bearer", jwtService.getAccessTokenTtlSeconds(), summary);
    }
}
