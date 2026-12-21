package com.smarterp.notification.controller;

import com.smarterp.notification.controller.NotificationHealthController;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationHealthControllerTest {
    private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new NotificationHealthController())
            .build();

    @Test
    void demoReturnsFakeNotifications() throws Exception {
        mockMvc.perform(get("/api/notifications/demo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notifications[0].recipient").value("client@example.com"));
    }
}
