package com.smarterp.sales.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarterp.sales.model.Product;
import com.smarterp.sales.controller.ProductController;
import com.smarterp.sales.dto.ProductDto;
import com.smarterp.sales.mapper.ProductMapper;
import com.smarterp.sales.repository.ProductRepository;
import com.smarterp.sales.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ProductControllerTest {
    private ProductRepository repository;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        repository = mock(ProductRepository.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
            new ProductController(new ProductService(repository, new ProductMapper()))).build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void createProductRejectsNegativeStock() throws Exception {
        ProductDto request = new ProductDto();
        request.setName("Laptop");
        request.setSku("PC-TEST");
        request.setPrice(new BigDecimal("899.00"));
        request.setStockQuantity(-1);

        mockMvc.perform(post("/api/sales/products")
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createProductReturnsCreated() throws Exception {
        Product saved = new Product();
        saved.setId(42L);
        saved.setName("Laptop");
        saved.setSku("PC-TEST");
        saved.setPrice(new BigDecimal("899.00"));
        saved.setStockQuantity(12);
        when(repository.existsBySkuIgnoreCase("PC-TEST")).thenReturn(false);
        when(repository.save(any(Product.class))).thenReturn(saved);

        mockMvc.perform(post("/api/sales/products")
                        .contentType("application/json")
                        .content("{\"name\":\"Laptop\",\"sku\":\"PC-TEST\",\"price\":899.00,\"stockQuantity\":12}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(42))
                .andExpect(jsonPath("$.sku").value("PC-TEST"));
    }
}
