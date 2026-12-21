package com.smarterp.sales.controller;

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
        mockMvc.perform(get("/api/sales/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("sales-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void demoReturnsFakeProducts() throws Exception {
        mockMvc.perform(get("/api/sales/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.products[0].sku").value("PC-001"));
    }
}
