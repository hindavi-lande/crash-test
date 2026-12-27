package com.example.dating.profile;

import com.example.dating.profile.dto.ProfilePhotoResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ProfilePhotoEndpointTest {

    private static final String PHOTO_ONE = "https://cdn.example.com/photos/one.jpg";
    private static final String PHOTO_TWO = "https://cdn.example.com/photos/two.jpg";
    private static final ObjectMapper JSON = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private ProfileService profileService;

    @Value("${app.security.username}")
    private String securityUsername;

    @Value("${app.security.password}")
    private String securityPassword;

    private Long profileId;

    @BeforeEach
    void setUp() {
        userProfileRepository.deleteAll();
        ProfilePhotoResponse seeded = profileService.createProfile("Test User");
        profileId = seeded.id();
    }

    @Test
    @WithMockUser
    void putSetsProfilePhotoAndPersistsIt() throws Exception {
        MvcResult result = mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(profileId, PHOTO_ONE)))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.displayName").value("Test User"))
                .andExpect(jsonPath("$.profilePhoto").value(PHOTO_ONE))
                .andExpect(jsonPath("$.updatedAt").isNotEmpty())
                .andReturn();

        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(Instant.parse(body.get("updatedAt").asText())).isNotNull();

        UserProfile reloaded = userProfileRepository.findById(profileId).orElseThrow();
        assertThat(reloaded.getProfilePhoto()).isEqualTo(PHOTO_ONE);
    }

    @Test
    @WithMockUser
    void secondPutReplacesExistingPhoto() throws Exception {
        mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(profileId, PHOTO_ONE)))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(profileId, PHOTO_TWO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhoto").value(PHOTO_TWO));

        UserProfile reloaded = userProfileRepository.findById(profileId).orElseThrow();
        assertThat(reloaded.getProfilePhoto()).isEqualTo(PHOTO_TWO);
    }

    @Test
    @WithMockUser
    void postSetsProfilePhotoLikePut() throws Exception {
        mockMvc.perform(post("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(profileId, PHOTO_ONE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(profileId))
                .andExpect(jsonPath("$.profilePhoto").value(PHOTO_ONE));

        UserProfile reloaded = userProfileRepository.findById(profileId).orElseThrow();
        assertThat(reloaded.getProfilePhoto()).isEqualTo(PHOTO_ONE);
    }

    @Test
    void basicAuthWithConfiguredUserReachesController() throws Exception {
        mockMvc.perform(put("/api/profile/photo")
                        .with(httpBasic(securityUsername, securityPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(profileId, PHOTO_ONE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePhoto").value(PHOTO_ONE));
    }

    @Test
    void unauthenticatedRequestIsRejectedWith401() throws Exception {
        mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(profileId, PHOTO_ONE)))
                .andExpect(status().isUnauthorized());

        UserProfile reloaded = userProfileRepository.findById(profileId).orElseThrow();
        assertThat(reloaded.getProfilePhoto()).isNull();
    }

    static Stream<Arguments> invalidPayloads() {
        String tooLong = "https://cdn.example.com/" + "a".repeat(2048);
        return Stream.of(
                Arguments.of("missing profileId", jsonWithoutProfileId(PHOTO_ONE), "profileId"),
                Arguments.of("null profileId", toJson(null, PHOTO_ONE), "profileId"),
                Arguments.of("zero profileId", toJson(0L, PHOTO_ONE), "profileId"),
                Arguments.of("negative profileId", toJson(-5L, PHOTO_ONE), "profileId"),
                Arguments.of("missing photo", jsonMissingPhotoField(), "profilePhoto"),
                Arguments.of("null photo", toJson(42L, null), "profilePhoto"),
                Arguments.of("blank photo", toJson(42L, "   "), "profilePhoto"),
                Arguments.of("relative photo", toJson(42L, "/photos/me.jpg"), "profilePhoto"),
                Arguments.of("ftp photo", toJson(42L, "ftp://cdn.example.com/me.jpg"), "profilePhoto"),
                Arguments.of("photo with whitespace", toJson(42L, "https://cdn.example.com/my photo.jpg"), "profilePhoto"),
                Arguments.of("over-length photo", toJson(42L, tooLong), "profilePhoto"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidPayloads")
    @WithMockUser
    void invalidPayloadReturns400WithFieldErrors(String description, String payload, String field) throws Exception {
        mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors").exists())
                .andExpect(jsonPath("$.errors." + field).exists());
    }

    @Test
    @WithMockUser
    void unknownProfileIdReturns404() throws Exception {
        long unknownId = profileId + 9999;
        mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(photoJson(unknownId, PHOTO_ONE)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @WithMockUser
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(put("/api/profile/photo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profileId\": 1, \"profilePhoto\": "))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    private String photoJson(Long id, String photo) throws Exception {
        return toJson(id, photo);
    }

    private static String toJson(Long id, String photo) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("profileId", id);
        body.put("profilePhoto", photo);
        try {
            return JSON.writeValueAsString(body);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize test payload", e);
        }
    }

    private static String jsonWithoutProfileId(String photo) {
        return "{\"profilePhoto\": \"" + photo + "\"}";
    }

    private static String jsonMissingPhotoField() {
        return "{\"profileId\": 42}";
    }
}
