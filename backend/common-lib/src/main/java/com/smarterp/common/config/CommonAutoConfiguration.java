package com.smarterp.common.config;

import com.smarterp.common.exception.GlobalExceptionHandler;
import com.smarterp.common.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.Duration;

/**
 * Picked up automatically by every service that depends on common-lib
 * (registered in META-INF/spring/...AutoConfiguration.imports).
 */
@AutoConfiguration
@EnableJpaAuditing
@Import(GlobalExceptionHandler.class)
public class CommonAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public JwtService jwtService(
            @Value("${smarterp.jwt.secret:change-me-to-a-long-random-secret-of-at-least-32-bytes}") String secret,
            @Value("${smarterp.jwt.access-token-validity:15m}") Duration accessTokenValidity) {
        return new JwtService(secret, accessTokenValidity);
    }
}
