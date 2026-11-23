package com.smarterp.partner.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PingControllerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new PingController()).build();

    @Test
    void pingReturnsServiceStatus() throws Exception {
        mockMvc.perform(get("/api/partners/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("partner-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void demoReturnsFakePartners() throws Exception {
        mockMvc.perform(get("/api/partners/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partners[0].name").value("Atlas SARL"));
    }
}
