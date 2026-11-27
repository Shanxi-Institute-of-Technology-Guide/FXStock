package com.fxstock.fxstock.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LoginRequiredTest {

    @Autowired
    private MockMvc mockMvc;

    private MockHttpSession registerAndLogin(String username) throws Exception {
        String credentials = "{\"username\":\"" + username + "\",\"password\":\"secret123\"}";
        mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(jsonPath("$.success").value(true));
        return (MockHttpSession) mockMvc
                .perform(post("/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
                .andExpect(jsonPath("$.success").value(true))
                .andReturn().getRequest().getSession(false);
    }

    @Test
    void protectedEndpointsRejectAnonymousRequests() throws Exception {
        String stock = "{\"symbol\":\"anon\",\"name\":\"Anon\",\"price\":1,\"totalShares\":10}";
        mockMvc.perform(post("/stocks").contentType(MediaType.APPLICATION_JSON).content(stock))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Login required"));
        mockMvc.perform(put("/stocks/ANON/price").param("price", "2"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/stocks/ANON"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/delete").param("username", "someone"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void readingStocksStaysPublic() throws Exception {
        mockMvc.perform(get("/stocks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void loggedInUserCanManageStocks() throws Exception {
        MockHttpSession session = registerAndLogin("stockadmin");
        String stock = "{\"symbol\":\"aapl\",\"name\":\"Apple Inc.\",\"price\":189.50,\"totalShares\":1000}";

        mockMvc.perform(post("/stocks").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(stock))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.symbol").value("AAPL"));
        mockMvc.perform(put("/stocks/AAPL/price").session(session).param("price", "192.10"))
                .andExpect(jsonPath("$.data.price").value(192.10));
        mockMvc.perform(delete("/stocks/AAPL").session(session))
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void userCannotDeleteSomeoneElse() throws Exception {
        registerAndLogin("victim");
        MockHttpSession attacker = registerAndLogin("attacker");

        mockMvc.perform(delete("/delete").session(attacker).param("username", "victim"))
                .andExpect(status().isForbidden());
    }

    @Test
    void userCanDeleteOwnAccountAndIsLoggedOut() throws Exception {
        MockHttpSession session = registerAndLogin("leaver");

        mockMvc.perform(delete("/delete").session(session).param("username", "leaver"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        assertTrue(session.isInvalid());
    }
}
