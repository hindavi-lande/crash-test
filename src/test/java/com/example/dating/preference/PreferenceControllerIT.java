package com.example.dating.preference;

import com.example.dating.IntegrationTestSupport;
import com.example.dating.common.Gender;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PreferenceControllerIT extends IntegrationTestSupport {

    @Test
    void putPreferencesCreatesAndUpdatesIdempotently() throws Exception {
        Registered user = register("pref@example.com", "password123", "Pref User", Gender.MALE, 30, "Pune",
                List.of("music"));

        String createBody = """
                {
                  "preferredGender": "FEMALE",
                  "minAge": 25,
                  "maxAge": 30,
                  "preferredCity": " Pune ",
                  "preferredInterests": ["music", "Hiking", "music"]
                }
                """;

        mockMvc.perform(put("/api/preferences")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.preferredGender").value("FEMALE"))
                .andExpect(jsonPath("$.minAge").value(25))
                .andExpect(jsonPath("$.maxAge").value(30))
                .andExpect(jsonPath("$.preferredCity").value("Pune"))
                .andExpect(jsonPath("$.preferredInterests.length()").value(2))
                .andExpect(jsonPath("$.preferredInterests").value(org.hamcrest.Matchers.containsInAnyOrder("music", "Hiking")));

        assertEquals(1, matchPreferenceRepository.count());

        mockMvc.perform(get("/api/preferences").header("Authorization", bearer(user.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preferredGender").value("FEMALE"))
                .andExpect(jsonPath("$.preferredCity").value("Pune"));

        String updateBody = """
                {
                  "preferredGender": "FEMALE",
                  "minAge": 28,
                  "maxAge": 40,
                  "preferredCity": "Mumbai",
                  "preferredInterests": ["travel"]
                }
                """;

        mockMvc.perform(put("/api/preferences")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minAge").value(28))
                .andExpect(jsonPath("$.maxAge").value(40))
                .andExpect(jsonPath("$.preferredCity").value("Mumbai"))
                .andExpect(jsonPath("$.preferredInterests.length()").value(1));

        assertEquals(1, matchPreferenceRepository.count());

        mockMvc.perform(get("/api/preferences").header("Authorization", bearer(user.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.minAge").value(28))
                .andExpect(jsonPath("$.maxAge").value(40))
                .andExpect(jsonPath("$.preferredCity").value("Mumbai"))
                .andExpect(jsonPath("$.preferredInterests[0]").value("travel"));
    }

    @Test
    void getPreferencesReturnsNotFoundWhenNoneSaved() throws Exception {
        Registered user = register("nopref@example.com", "password123", "No Pref", Gender.FEMALE, 27, "Delhi",
                List.of());

        mockMvc.perform(get("/api/preferences").header("Authorization", bearer(user.token())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No match preferences found for the current user"))
                .andExpect(jsonPath("$.path").value("/api/preferences"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void invalidPreferencesReturnValidationErrors() throws Exception {
        Registered user = register("invalidpref@example.com", "password123", "Invalid Pref", Gender.MALE, 30, "Pune",
                List.of());

        mockMvc.perform(put("/api/preferences")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"minAge": 40, "maxAge": 30}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.ageRangeValid").exists())
                .andExpect(jsonPath("$.path").value("/api/preferences"));

        mockMvc.perform(put("/api/preferences")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"minAge": 17}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.minAge").exists());

        mockMvc.perform(put("/api/preferences")
                        .header("Authorization", bearer(user.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.atLeastOneCriterionPresent").exists());

        assertEquals(0, matchPreferenceRepository.count());
    }

    @Test
    void preferencesRequireAuthentication() throws Exception {
        mockMvc.perform(get("/api/preferences"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/preferences"));

        mockMvc.perform(put("/api/preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"preferredGender": "FEMALE"}
                                """))
                .andExpect(status().isUnauthorized());

        assertTrue(userRepository.count() == 0);
    }
}
