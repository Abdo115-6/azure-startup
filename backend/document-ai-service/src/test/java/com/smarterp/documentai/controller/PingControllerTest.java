package com.smarterp.documentai.controller;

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
        mockMvc.perform(get("/api/documents/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("document-ai-service"))
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void demoReturnsFakeDocuments() throws Exception {
        mockMvc.perform(get("/api/documents/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documents[0].name").value("invoice-001.pdf"));
    }
}
