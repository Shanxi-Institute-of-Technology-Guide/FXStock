package com.fxstock.fxstock.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HoldingControllerTest {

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

    private void createStock(MockHttpSession session, String symbol, String price, long totalShares)
            throws Exception {
        String body = "{\"symbol\":\"" + symbol + "\",\"name\":\"" + symbol + " Corp\",\"price\":"
                + price + ",\"totalShares\":" + totalShares + "}";
        mockMvc.perform(post("/stocks").session(session).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.success").value(true));
    }

    private ResultActions trade(MockHttpSession session, String action, String symbol, long quantity)
            throws Exception {
        String body = "{\"symbol\":\"" + symbol + "\",\"quantity\":" + quantity + "}";
        return mockMvc.perform(post("/holdings/" + action).session(session)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void holdingsRequireLogin() throws Exception {
        mockMvc.perform(get("/holdings")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/holdings/buy").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"symbol\":\"X\",\"quantity\":1}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void buyTwiceAveragesCostThenSellDownToZero() throws Exception {
        MockHttpSession session = registerAndLogin("trader1");
        createStock(session, "HOLDA", "100", 1000);

        trade(session, "buy", "holda", 10)
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.symbol").value("HOLDA"))
                .andExpect(jsonPath("$.data.quantity").value(10))
                .andExpect(jsonPath("$.data.averageCost").value(100));

        mockMvc.perform(put("/stocks/HOLDA/price").session(session).param("price", "200"));
        trade(session, "buy", "HOLDA", 10)
                .andExpect(jsonPath("$.data.quantity").value(20))
                .andExpect(jsonPath("$.data.averageCost").value(150.0))   // (10*100 + 10*200) / 20
                .andExpect(jsonPath("$.data.unrealizedProfit").value(1000.0)); // (200-150) * 20

        trade(session, "sell", "HOLDA", 5)
                .andExpect(jsonPath("$.data.quantity").value(15))
                .andExpect(jsonPath("$.data.averageCost").value(150.0));

        mockMvc.perform(get("/holdings").session(session))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].symbol").value("HOLDA"));

        trade(session, "sell", "HOLDA", 15)
                .andExpect(jsonPath("$.data.quantity").value(0));
        mockMvc.perform(get("/holdings").session(session))
                .andExpect(jsonPath("$.data.length()").value(0));
    }

    @Test
    void cannotSellMoreThanOwnedOrBuyMoreThanAvailable() throws Exception {
        MockHttpSession buyer = registerAndLogin("trader2");
        MockHttpSession other = registerAndLogin("trader3");
        createStock(buyer, "HOLDB", "10", 100);

        trade(buyer, "sell", "HOLDB", 1)
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("You don't own any shares of HOLDB"));

        trade(buyer, "buy", "HOLDB", 70).andExpect(jsonPath("$.success").value(true));
        trade(buyer, "sell", "HOLDB", 71)
                .andExpect(jsonPath("$.message").value("You only own 70 shares of HOLDB"));

        trade(other, "buy", "HOLDB", 31)
                .andExpect(jsonPath("$.message").value("Only 30 shares of HOLDB are available"));
        trade(other, "buy", "HOLDB", 0)
                .andExpect(jsonPath("$.message").value("Quantity must be positive"));
        trade(other, "buy", "NOPE", 1)
                .andExpect(jsonPath("$.message").value("Stock not found: NOPE"));
    }

    @Test
    void cannotDeleteStockOrAccountWhileSharesAreHeld() throws Exception {
        MockHttpSession session = registerAndLogin("trader4");
        createStock(session, "HOLDC", "5", 100);
        trade(session, "buy", "HOLDC", 1).andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(delete("/stocks/HOLDC").session(session))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Cannot delete HOLDC: users still hold its shares"));
        mockMvc.perform(delete("/delete").session(session).param("username", "trader4"))
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Sell all your shares before deleting your account"));

        trade(session, "sell", "HOLDC", 1);
        mockMvc.perform(delete("/stocks/HOLDC").session(session))
                .andExpect(jsonPath("$.success").value(true));
        mockMvc.perform(delete("/delete").session(session).param("username", "trader4"))
                .andExpect(jsonPath("$.success").value(true));
    }
}
