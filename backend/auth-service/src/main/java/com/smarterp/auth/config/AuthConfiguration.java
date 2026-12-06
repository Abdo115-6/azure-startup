package com.smarterp.auth.config;

import com.smarterp.common.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;

@Configuration
public class AuthConfiguration {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtService jwtService(
            @Value("${smarterp.jwt.secret}") String secret,
            @Value("${smarterp.jwt.access-token-validity:15m}") Duration accessTokenValidity) {
        return new JwtService(secret, accessTokenValidity);
    }
}