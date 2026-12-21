package com.smarterp.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";

    private final JwtService jwtService = new JwtService(SECRET, Duration.ofMinutes(5));

    @Test
    void generatedTokenCanBeParsed() {
        String token = jwtService.generateToken("comptable@smarterp.ma", List.of("ACCOUNTANT"));

        Claims claims = jwtService.parse(token);

        assertThat(claims.getSubject()).isEqualTo("comptable@smarterp.ma");
        assertThat(jwtService.extractRoles(claims)).containsExactly("ACCOUNTANT");
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        JwtService other = new JwtService("another-secret-another-secret-another-1", Duration.ofMinutes(5));
        String token = other.generateToken("intruder", List.of("ADMIN"));

        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService shortLived = new JwtService(SECRET, Duration.ofSeconds(-1));
        String token = shortLived.generateToken("user", List.of());

        assertThatThrownBy(() -> jwtService.parse(token)).isInstanceOf(JwtException.class);
    }
}
