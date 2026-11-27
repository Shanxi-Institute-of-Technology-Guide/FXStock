package com.fxstock.fxstock.controller;

import com.fxstock.fxstock.entity.User;
import com.fxstock.fxstock.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Input validation, HTTP status codes and account rules. */
@SpringBootTest
@AutoConfigureMockMvc
class ValidationAndErrorsTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post("/register").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"));
    }

    private MockHttpSession registerAndLogin(String username) throws Exception {
        register("{\"username\":\"" + username + "\",\"password\":\"secret123\"}")
                .andExpect(status().isOk());
        return (MockHttpSession) login(username, "secret123")
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private ResultActions createStock(MockHttpSession session, String json) throws Exception {
        return mockMvc.perform(post("/stocks").session(session)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ---- registration and login ----

    @Test
    void registerRejectsShortPassword() throws Exception {
        register("{\"username\":\"shortpw\",\"password\":\"abc\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Password must be 8-72 characters"));
    }

    @Test
    void registerRejectsInvalidUsernameAndEmail() throws Exception {
        register("{\"username\":\"has space\",\"password\":\"secret123\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Username must be")));
        register("{\"username\":\"bademail\",\"password\":\"secret123\",\"email\":\"not-an-email\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Email is not valid"));
    }

    @Test
    void malformedJsonGetsResultBody() throws Exception {
        register("{not json")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    @Test
    void usernamesAreCaseInsensitive() throws Exception {
        register("{\"username\":\"Carol\",\"password\":\"secret123\"}").andExpect(status().isOk());
        register("{\"username\":\"carol\",\"password\":\"secret123\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username is already taken"));

        MockHttpSession session = (MockHttpSession) login("CAROL", "secret123")
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
        // The session holds the stored name, so later checks match it.
        mockMvc.perform(get("/me").session(session)).andExpect(jsonPath("$.data").value("carol"));
        mockMvc.perform(delete("/delete").session(session).param("username", "Carol"))
                .andExpect(status().isOk());
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        registerAndLogin("wrongpw");
        login("wrongpw", "not-the-password")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void deactivatedUserCannotLogIn() throws Exception {
        registerAndLogin("disabled");
        User user = userRepository.findByUsername("disabled").orElseThrow();
        user.setActive(false);
        userRepository.save(user);

        login("disabled", "secret123").andExpect(status().isUnauthorized());
    }

    @Test
    void genderIsStoredAsText() throws Exception {
        register("{\"username\":\"erin\",\"password\":\"secret123\",\"gender\":\"FEMALE\"}")
                .andExpect(status().isOk());
        String stored = jdbcTemplate.queryForObject(
                "select gender from users where username = 'erin'", String.class);
        assertEquals("FEMALE", stored);
    }

    // ---- stocks ----

    @Test
    void stockSymbolMustBeUrlSafe() throws Exception {
        MockHttpSession session = registerAndLogin("symbolcheck");
        createStock(session, "{\"symbol\":\"A/B\",\"name\":\"Slash\",\"price\":1,\"totalShares\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Symbol must be")));
    }

    @Test
    void stockFieldsThatDontFitTheDatabaseAreRejected() throws Exception {
        MockHttpSession session = registerAndLogin("fitcheck");
        String longName = "x".repeat(300);
        createStock(session, "{\"symbol\":\"LONG\",\"name\":\"" + longName + "\",\"price\":1,\"totalShares\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Name is too long"));
        createStock(session, "{\"symbol\":\"FINE\",\"name\":\"Fine\",\"price\":1.23456,\"totalShares\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Price can have at most 4 decimal places"));
        createStock(session, "{\"symbol\":\"HUGE\",\"name\":\"Huge\",\"price\":1e20,\"totalShares\":10}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Price is too large"));
    }

    @Test
    void stockErrorsUseProperStatusCodes() throws Exception {
        MockHttpSession session = registerAndLogin("stockstatus");
        String stock = "{\"symbol\":\"STAT\",\"name\":\"Status Co\",\"price\":10,\"totalShares\":10}";
        createStock(session, stock).andExpect(status().isOk());
        createStock(session, stock)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Stock STAT already exists"));

        mockMvc.perform(get("/stocks/NOSUCH"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Stock not found: NOSUCH"));
        mockMvc.perform(delete("/stocks/NOSUCH").session(session))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/stocks/STAT/price").session(session).param("price", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    // ---- trading ----

    @Test
    void tradeErrorsUseProperStatusCodes() throws Exception {
        MockHttpSession session = registerAndLogin("tradestatus");
        createStock(session, "{\"symbol\":\"TRD\",\"name\":\"Trade Co\",\"price\":10,\"totalShares\":5}")
                .andExpect(status().isOk());

        mockMvc.perform(post("/holdings/buy").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"TRD\",\"quantity\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Quantity must be positive"));
        mockMvc.perform(post("/holdings/buy").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"TRD\",\"quantity\":6}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/holdings/sell").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"TRD\",\"quantity\":1}"))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/holdings/buy").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"NOPE\",\"quantity\":1}"))
                .andExpect(status().isNotFound());
    }
}
