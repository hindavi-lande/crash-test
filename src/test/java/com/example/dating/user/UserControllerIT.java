package com.example.dating.user;

import com.example.dating.IntegrationTestSupport;
import com.example.dating.common.Gender;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserControllerIT extends IntegrationTestSupport {

    @Test
    void listsRegisteredUsersExcludingCallerWithoutSensitiveFields() throws Exception {
        Registered caller = register("caller@example.com", "password123", "Caller", Gender.MALE, 30, "Pune",
                List.of("music"));
        register("alice@example.com", "password123", "Alice", Gender.FEMALE, 27, "Pune", List.of("hiking"));
        register("bob@example.com", "password123", "Bob", Gender.MALE, 35, "Mumbai", List.of("travel"));
        register("cara@example.com", "password123", "Cara", Gender.FEMALE, 29, "Delhi", List.of("reading"));

        String response = mockMvc.perform(get("/api/users")
                        .param("page", "0")
                        .param("size", "20")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.hasNext").value(false))
                .andReturn().getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        assertEquals(3, root.path("items").size());
        List<String> names = new ArrayList<>();
        for (JsonNode item : root.path("items")) {
            names.add(item.path("displayName").asText());
            assertFalse(item.has("email"));
            assertFalse(item.has("password"));
            assertFalse(item.has("passwordHash"));
            assertFalse(item.has("password_hash"));
            assertFalse(item.has("roles"));
            assertTrue(item.has("id"));
            assertTrue(item.has("gender"));
            assertTrue(item.has("age"));
            assertTrue(item.has("city"));
            assertTrue(item.has("interests"));
        }
        assertFalse(names.contains("Caller"));
        assertTrue(names.containsAll(List.of("Alice", "Bob", "Cara")));
    }

    @Test
    void supportsPaginationAndSorting() throws Exception {
        Registered caller = register("caller2@example.com", "password123", "Caller2", Gender.MALE, 30, "Pune",
                List.of());
        register("young@example.com", "password123", "Young", Gender.FEMALE, 25, "Pune", List.of());
        register("middle@example.com", "password123", "Middle", Gender.FEMALE, 30, "Pune", List.of());
        register("older@example.com", "password123", "Older", Gender.FEMALE, 35, "Pune", List.of());

        mockMvc.perform(get("/api/users")
                        .param("page", "0")
                        .param("size", "2")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.last").value(false));

        mockMvc.perform(get("/api/users")
                        .param("page", "1")
                        .param("size", "2")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.hasNext").value(false));

        mockMvc.perform(get("/api/users")
                        .param("sort", "age,desc")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].age").value(35))
                .andExpect(jsonPath("$.items[2].age").value(25));

        mockMvc.perform(get("/api/users")
                        .param("sort", "unknown,asc")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void emptyListingReturnsEmptyItemsWithPagingMetadata() throws Exception {
        Registered caller = register("alone@example.com", "password123", "Alone", Gender.MALE, 30, "Pune",
                List.of());

        mockMvc.perform(get("/api/users").header("Authorization", bearer(caller.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items").isArray())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    void rejectsUnauthenticatedAndInvalidPaging() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        Registered caller = register("paging@example.com", "password123", "Paging", Gender.MALE, 30, "Pune",
                List.of());

        mockMvc.perform(get("/api/users").param("size", "0")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/users").param("size", "101")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/users").param("page", "-1")
                        .header("Authorization", bearer(caller.token())))
                .andExpect(status().isBadRequest());
    }
}
