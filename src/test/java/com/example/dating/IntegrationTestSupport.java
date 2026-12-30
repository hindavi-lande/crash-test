package com.example.dating;

import com.example.dating.common.Gender;
import com.example.dating.preference.MatchPreferenceRepository;
import com.example.dating.profile.ProfileRepository;
import com.example.dating.user.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class IntegrationTestSupport {

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected ProfileRepository profileRepository;

    @Autowired
    protected MatchPreferenceRepository matchPreferenceRepository;

    @BeforeEach
    void cleanDatabase() {
        matchPreferenceRepository.deleteAll();
        profileRepository.deleteAll();
        userRepository.deleteAll();
    }

    protected Registered register(String email, String password, String displayName, Gender gender, Integer age,
                                  String city, List<String> interests) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("email", email);
        body.put("password", password);
        body.put("displayName", displayName);
        body.put("gender", gender);
        body.put("age", age);
        body.put("city", city);
        body.put("interests", interests);

        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode root = objectMapper.readTree(response);
        return new Registered(root.path("token").asText(), root.path("user").path("id").asLong());
    }

    protected String bearer(String token) {
        return "Bearer " + token;
    }

    protected record Registered(String token, long userId) {
    }
}
