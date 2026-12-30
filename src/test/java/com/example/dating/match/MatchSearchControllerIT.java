package com.example.dating.match;

import com.example.dating.IntegrationTestSupport;
import com.example.dating.common.Gender;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MatchSearchControllerIT extends IntegrationTestSupport {

    @Test
    void searchRanksCandidatesByPreferencesAndExcludesCaller() throws Exception {
        Fixture fixture = seed();

        String response = mockMvc.perform(get("/api/matches/search")
                        .param("page", "0")
                        .param("size", "20")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andReturn().getResponse().getContentAsString();

        JsonNode items = objectMapper.readTree(response).path("items");
        assertEquals("Alice", items.get(0).path("displayName").asText());
        assertEquals(fixture.alice().userId(), items.get(0).path("userId").asLong());
        assertEquals("Cara", items.get(1).path("displayName").asText());
        assertTrue(items.get(0).path("score").asDouble() > items.get(1).path("score").asDouble());

        List<String> firstCriteria = new ArrayList<>();
        items.get(0).path("matchedCriteria").forEach(node -> firstCriteria.add(node.asText()));
        assertTrue(firstCriteria.contains("GENDER"));
        assertTrue(firstCriteria.contains("AGE_RANGE"));
        assertTrue(firstCriteria.contains("CITY"));

        List<String> names = new ArrayList<>();
        for (JsonNode item : items) {
            names.add(item.path("displayName").asText());
            assertFalse(item.has("email"));
            assertFalse(item.has("passwordHash"));
        }
        assertFalse(names.contains("Caller"));
        assertFalse(names.contains("Bob"));
        assertFalse(names.contains("Dana"));
    }

    @Test
    void requestFiltersOverridePreferences() throws Exception {
        Fixture fixture = seed();

        mockMvc.perform(get("/api/matches/search")
                        .param("gender", "MALE")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].displayName").value("Bob"));

        mockMvc.perform(get("/api/matches/search")
                        .param("interest", "hiking")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].displayName").value("Alice"));
    }

    @Test
    void searchWithoutPreferencesRequiresFilters() throws Exception {
        Fixture fixture = seed();
        Registered newbie = register("newbie@example.com", "password123", "Newbie", Gender.FEMALE, 30, "Pune",
                List.of("music"));

        mockMvc.perform(get("/api/matches/search")
                        .header("Authorization", bearer(newbie.token())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("No match preferences found and no search filters supplied"))
                .andExpect(jsonPath("$.path").value("/api/matches/search"));

        mockMvc.perform(get("/api/matches/search")
                        .param("gender", "FEMALE")
                        .header("Authorization", bearer(newbie.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items.length()").value(3));
        assertTrue(fixture.alice().userId() > 0);
    }

    @Test
    void validatesSearchParameters() throws Exception {
        Fixture fixture = seed();

        mockMvc.perform(get("/api/matches/search")
                        .param("minAge", "40")
                        .param("maxAge", "30")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.ageRangeValid").exists());

        mockMvc.perform(get("/api/matches/search")
                        .param("minAge", "17")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.minAge").exists());

        mockMvc.perform(get("/api/matches/search")
                        .param("size", "101")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.size").exists());

        mockMvc.perform(get("/api/matches/search"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void searchRespectsPagination() throws Exception {
        Fixture fixture = seed();

        mockMvc.perform(get("/api/matches/search")
                        .param("page", "0")
                        .param("size", "1")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.items[0].displayName").value("Alice"));

        mockMvc.perform(get("/api/matches/search")
                        .param("page", "1")
                        .param("size", "1")
                        .header("Authorization", bearer(fixture.caller().token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].displayName").value("Cara"))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    private Fixture seed() throws Exception {
        Registered caller = register("caller@example.com", "password123", "Caller", Gender.MALE, 34, "Pune",
                List.of("music"));
        Registered alice = register("alice@example.com", "password123", "Alice", Gender.FEMALE, 30, "Pune",
                List.of("music", "hiking", "travel"));
        Registered bob = register("bob@example.com", "password123", "Bob", Gender.MALE, 30, "Pune",
                List.of("music", "hiking", "travel"));
        Registered cara = register("cara@example.com", "password123", "Cara", Gender.FEMALE, 30, "Mumbai",
                List.of("music"));
        Registered dana = register("dana@example.com", "password123", "Dana", Gender.FEMALE, 40, "Pune",
                List.of("music", "hiking", "travel"));

        mockMvc.perform(put("/api/preferences")
                        .header("Authorization", bearer(caller.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "preferredGender": "FEMALE",
                                  "minAge": 25,
                                  "maxAge": 35,
                                  "preferredCity": "Pune",
                                  "preferredInterests": ["music", "hiking", "travel"]
                                }
                                """))
                .andExpect(status().isOk());

        return new Fixture(caller, alice, bob, cara, dana);
    }

    private record Fixture(Registered caller, Registered alice, Registered bob, Registered cara,
                           Registered dana) {
    }
}
