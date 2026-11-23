package com.smarterp.company.controller;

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
        mockMvc.perform(get("/api/company/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("company-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void demoReturnsFakeCompanies() throws Exception {
        mockMvc.perform(get("/api/company/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.companies[0].name").value("Atlas SARL"));
    }
}
