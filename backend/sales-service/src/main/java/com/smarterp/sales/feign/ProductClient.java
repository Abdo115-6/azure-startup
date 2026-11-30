package com.smarterp.sales.feign;

import com.smarterp.sales.dto.ProductDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "sales-service", contextId = "productLookupClient", url = "${smarterp.feign.product-url:}")
public interface ProductClient {

    @GetMapping("/api/sales/products/{id}")
    ProductDto getProductById(@PathVariable("id") Long id);
}
