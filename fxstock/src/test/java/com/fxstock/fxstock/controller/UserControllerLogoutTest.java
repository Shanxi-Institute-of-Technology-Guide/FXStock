package com.fxstock.fxstock.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerLogoutTest {

    private static final String CREDENTIALS = "{\"username\":\"alice\",\"password\":\"secret123\"}";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void logoutWithoutLoginFails() throws Exception {
        mockMvc.perform(post("/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Not logged in"));
    }

    @Test
    void loginThenLogoutEndsSession() throws Exception {
        mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(jsonPath("$.success").value(true));

        MockHttpSession session = (MockHttpSession) mockMvc
                .perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(CREDENTIALS))
                .andExpect(jsonPath("$.success").value(true))
                .andReturn().getRequest().getSession(false);
        assertNotNull(session);

        mockMvc.perform(get("/me").session(session))
                .andExpect(jsonPath("$.data").value("alice"));

        mockMvc.perform(post("/logout").session(session))
                .andExpect(jsonPath("$.success").value(true));
        assertTrue(session.isInvalid());

        mockMvc.perform(get("/me"))
                .andExpect(jsonPath("$.success").value(false));

        // A second logout with the same (now ended) session is rejected.
        mockMvc.perform(post("/logout").session(session))
                .andExpect(jsonPath("$.success").value(false));
    }
}
