package com.smarterp.sales.mapper;

import com.smarterp.sales.dto.ProductDto;
import com.smarterp.sales.model.Product;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class ProductMapper {

    public Product toEntity(ProductDto dto) {
        Product product = new Product();
        update(product, dto);
        return product;
    }

    public void update(Product product, ProductDto dto) {
        product.setName(dto.getName().trim());
        product.setSku(dto.getSku().trim().toUpperCase(Locale.ROOT));
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        product.setStockQuantity(dto.getStockQuantity());
    }

    public ProductDto toDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setSku(product.getSku());
        dto.setDescription(product.getDescription());
        dto.setPrice(product.getPrice());
        dto.setStockQuantity(product.getStockQuantity());
        return dto;
    }
}