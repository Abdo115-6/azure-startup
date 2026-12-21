package com.smarterp.sales.service;

import com.smarterp.common.exception.BusinessException;
import com.smarterp.common.exception.ResourceNotFoundException;
import com.smarterp.sales.dto.ProductDto;
import com.smarterp.sales.mapper.ProductMapper;
import com.smarterp.sales.model.Product;
import com.smarterp.sales.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductService {

    private final ProductRepository repository;
    private final ProductMapper mapper;

    @Transactional(readOnly = true)
    public List<ProductDto> listProducts() {
        return repository.findAll().stream().map(mapper::toDto).toList();
    }

    public ProductDto createProduct(ProductDto request) {
        ensureSkuAvailable(request.getSku(), null);
        return mapper.toDto(repository.save(mapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public ProductDto getProduct(Long id) {
        return mapper.toDto(find(id));
    }

    public ProductDto updateProduct(Long id, ProductDto request) {
        Product product = find(id);
        ensureSkuAvailable(request.getSku(), id);
        mapper.update(product, request);
        return mapper.toDto(repository.save(product));
    }

    public void deleteProduct(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Product", id);
        }
        repository.deleteById(id);
    }

    private Product find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    private void ensureSkuAvailable(String sku, Long currentId) {
        String normalizedSku = sku.trim().toUpperCase(Locale.ROOT);
        boolean exists = currentId == null
                ? repository.existsBySkuIgnoreCase(normalizedSku)
                : repository.existsBySkuIgnoreCaseAndIdNot(normalizedSku, currentId);
        if (exists) {
            throw new BusinessException("Product SKU already exists");
        }
    }
}