package com.smarterp.sales.feign;

import com.smarterp.sales.exception.ExternalServiceUnavailableException;
import com.smarterp.sales.dto.ProductDto;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cache.caffeine.CaffeineCacheManager;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResilientRemoteReadsTest {
    private ResilientRemoteReads reads;
    private CaffeineCacheManager cacheManager;
    private CallNotPermittedException outage;

    @BeforeEach
    void setUp() {
        cacheManager = new CaffeineCacheManager("partners", "products");
        reads = new ResilientRemoteReads(mock(PartnerClient.class), mock(ProductClient.class), cacheManager);
        outage = CallNotPermittedException.createCallNotPermittedException(CircuitBreaker.ofDefaults("unavailable"));
    }

    @Test
    void lookupReturnsCachedPartnerOnOutage() {
        PartnerDto snapshot = new PartnerDto();
        snapshot.setId(1L);
        snapshot.setName("Atlas SARL");
        cacheManager.getCache("partners").put(1L, snapshot);
        assertEquals("Atlas SARL", reads.partnerReadFallback(1L, outage).getName());
    }

    @Test
    void lookupReturnsNullEnrichmentWithoutCache() {
        ProductDto placeholder = reads.productReadFallback(99L, outage);
        assertEquals(99L, placeholder.getId());
        assertNull(placeholder.getName());
        assertNull(placeholder.getPrice());
    }

    @Test
    void writeAlwaysFailsEvenWhenCacheExists() {
        PartnerDto snapshot = new PartnerDto();
        snapshot.setId(1L);
        snapshot.setState(1);
        cacheManager.getCache("partners").put(1L, snapshot);
        assertThrows(ExternalServiceUnavailableException.class,
                () -> reads.partnerWriteFallback(1L, outage));
    }

    @Test
    void businessErrorsAreNotHiddenByFallback() {
        IllegalArgumentException businessFailure = new IllegalArgumentException("Invalid input");
        assertSame(businessFailure,
                assertThrows(IllegalArgumentException.class,
                        () -> reads.partnerReadFallback(1L, businessFailure)));
    }
}
