package com.smarterp.sales.feign;

import com.smarterp.sales.exception.ExternalServiceUnavailableException;
import com.smarterp.sales.dto.ProductDto;
import feign.FeignException;
import feign.RetryableException;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

/**
 * V6: resilient gateway around both existing Feign clients. Annotated methods
 * execute via Spring AOP because they are invoked from SalesOrderService (not
 * from this class). Only consultation may use potentially stale cached values.
 */
@Service
@RequiredArgsConstructor
public class ResilientRemoteReads {
    private static final Logger log = LoggerFactory.getLogger(ResilientRemoteReads.class);

    private final PartnerClient partnerClient;
    private final ProductClient productClient;
    private final CacheManager cacheManager;

    @Retry(name = "partners", fallbackMethod = "partnerReadFallback")
    @CircuitBreaker(name = "partners")
    @Bulkhead(name = "partners")
    public PartnerDto partnerForRead(Long id) {
        PartnerDto dto = partnerClient.getPartnerById(id);
        putCache("partners", id, dto);
        return dto;
    }

    @Retry(name = "products", fallbackMethod = "productReadFallback")
    @CircuitBreaker(name = "products")
    @Bulkhead(name = "products")
    public ProductDto productForRead(Long id) {
        ProductDto dto = productClient.getProductById(id);
        putCache("products", id, dto);
        return dto;
    }

    @Retry(name = "partners", fallbackMethod = "partnerWriteFallback")
    @CircuitBreaker(name = "partners")
    @Bulkhead(name = "partners")
    public PartnerDto partnerForWrite(Long id) {
        PartnerDto dto = partnerClient.getPartnerById(id);
        putCache("partners", id, dto);
        return dto;
    }

    @Retry(name = "products", fallbackMethod = "productWriteFallback")
    @CircuitBreaker(name = "products")
    @Bulkhead(name = "products")
    public ProductDto productForWrite(Long id) {
        ProductDto dto = productClient.getProductById(id);
        putCache("products", id, dto);
        return dto;
    }

    // Do not hide domain errors such as Feign 404; only infrastructure failures
    // (network, timeout, HTTP 5xx, circuit open or saturated bulkhead) degrade.
    PartnerDto partnerReadFallback(Long id, RuntimeException ex) {
        if (!isUnavailable(ex)) throw ex;
        // A saturated bulkhead must not consume a stale cached snapshot.
        if (ex instanceof BulkheadFullException) return emptyPartner(id);
        PartnerDto cached = getCache("partners", id, PartnerDto.class);
        log.warn("Partner {} unavailable; consultation fallback={}", id, cached != null ? "cache" : "null fields");
        return cached != null ? cached : emptyPartner(id);
    }

    ProductDto productReadFallback(Long id, RuntimeException ex) {
        if (!isUnavailable(ex)) throw ex;
        if (ex instanceof BulkheadFullException) return emptyProduct(id);
        ProductDto cached = getCache("products", id, ProductDto.class);
        log.warn("Product {} unavailable; consultation fallback={}", id, cached != null ? "cache" : "null fields");
        return cached != null ? cached : emptyProduct(id);
    }

    PartnerDto partnerWriteFallback(Long id, RuntimeException ex) {
        if (!isUnavailable(ex)) throw ex;
        throw new ExternalServiceUnavailableException(
                "Partner service unavailable: order cannot be validated right now");
    }

    ProductDto productWriteFallback(Long id, RuntimeException ex) {
        if (!isUnavailable(ex)) throw ex;
        throw new ExternalServiceUnavailableException(
                "Product service unavailable: order cannot be validated right now");
    }

    private boolean isUnavailable(RuntimeException ex) {
        if (ex instanceof CallNotPermittedException || ex instanceof RetryableException
                || ex instanceof BulkheadFullException) {
            return true;
        }
        return ex instanceof FeignException feign && (feign.status() == -1 || feign.status() >= 500);
    }

    private PartnerDto emptyPartner(Long id) {
        PartnerDto dto = new PartnerDto();
        dto.setId(id);
        return dto;
    }

    private ProductDto emptyProduct(Long id) {
        ProductDto dto = new ProductDto();
        dto.setId(id);
        return dto;
    }

    private void putCache(String cacheName, Long id, Object value) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null && value != null) cache.put(id, value);
    }

    private <T> T getCache(String cacheName, Long id, Class<T> type) {
        Cache cache = cacheManager.getCache(cacheName);
        return cache == null ? null : cache.get(id, type);
    }
}
