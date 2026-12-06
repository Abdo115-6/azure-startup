package com.smarterp.partner.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarterp.partner.model.Partner;
import com.smarterp.partner.controller.PartnerController;
import com.smarterp.partner.dto.PartnerDto;
import com.smarterp.partner.repository.PartnerRepository;
import com.smarterp.partner.mapper.PartnerMapper;
import com.smarterp.partner.service.PartnerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PartnerControllerTest {
    private PartnerRepository repository;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        repository = mock(PartnerRepository.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
            new PartnerController(new PartnerService(repository, new PartnerMapper()))).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void createPartnerRejectsInvalidEmail() throws Exception {
        PartnerDto request = new PartnerDto();
        request.setName("Atlas");
        request.setEmail("invalid");
        request.setState(1);

        mockMvc.perform(post("/api/partners")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createPartnerReturnsCreated() throws Exception {
        Partner saved = new Partner();
        saved.setId(12L);
        saved.setName("Atlas");
        saved.setEmail("atlas@example.com");
        saved.setState(1);
        when(repository.existsByEmailIgnoreCase("atlas@example.com")).thenReturn(false);
        when(repository.save(any(Partner.class))).thenReturn(saved);

        mockMvc.perform(post("/api/partners")
                        .contentType("application/json")
                        .content("{\"name\":\"Atlas\",\"email\":\"atlas@example.com\",\"state\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.email").value("atlas@example.com"));
    }
}
