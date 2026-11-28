package com.floatchat.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end security behaviour over HTTP: 401 vs 403, role gating, rate limiting, password policy. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String login(String email, String password) throws Exception {
        MvcResult r = mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn();
        JsonNode n = json.readTree(r.getResponse().getContentAsString());
        return n.get("token").asText();
    }

    @Test
    void protectedEndpointWithoutTokenIs401() throws Exception {
        mvc.perform(get("/dashboard/stats")).andExpect(status().isUnauthorized());
    }

    @Test
    void garbageTokenIs401NotServerError() throws Exception {
        mvc.perform(get("/dashboard/stats").header("Authorization", "Bearer not.a.jwt")).andExpect(status().isUnauthorized());
    }

    @Test
    void studentCannotReachAdminApiButAdminCan() throws Exception {
        String student = login("student@floatchat.in", "Password@123");
        mvc.perform(get("/admin/users").header("Authorization", "Bearer " + student)).andExpect(status().isForbidden());
        String admin = login("admin@floatchat.in", "Password@123");
        mvc.perform(get("/admin/users").header("Authorization", "Bearer " + admin)).andExpect(status().isOk());
    }

    @Test
    void studentCannotGenerateReports() throws Exception {
        String student = login("student@floatchat.in", "Password@123");
        mvc.perform(post("/reports/generate").header("Authorization", "Bearer " + student)
                .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"x\"}")).andExpect(status().isForbidden());
    }

    @Test
    void registrationEnforcesPasswordPolicyAndNeverCreatesAdmin() throws Exception {
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"A\",\"email\":\"weak@x.in\",\"password\":\"password\",\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Sneaky\",\"email\":\"sneaky@x.in\",\"password\":\"Strong123\",\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void repeatedBadLoginsAreRateLimited() throws Exception {
        String body = "{\"email\":\"researcher@floatchat.in\",\"password\":\"wrong-pass\"}";
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isTooManyRequests());
    }
}
