package com.smarterp.accounting.controller;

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
        mockMvc.perform(get("/api/accounting/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("accounting-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void demoReturnsFakeEntries() throws Exception {
        mockMvc.perform(get("/api/accounting/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[0].reference").value("INV-2026-001"));
    }
}
