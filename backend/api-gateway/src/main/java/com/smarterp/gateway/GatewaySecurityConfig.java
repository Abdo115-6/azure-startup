package com.smarterp.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.ServerSecurityContextRepository;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
public class GatewaySecurityConfig {

    @Bean
    SecretKey jwtSecretKey(@Value("${smarterp.jwt.secret:change-me-to-a-long-random-secret-of-at-least-32-bytes}") String secret) {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Bean
    SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http,
                                                      ServerSecurityContextRepository contextRepository) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .securityContextRepository(contextRepository)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .pathMatchers("/api/auth/**", "/actuator/**").permitAll()
                        .anyExchange().authenticated())
                .build();
    }

    @Bean
    ServerSecurityContextRepository jwtSecurityContextRepository(ReactiveAuthenticationManager authenticationManager) {
        return new JwtSecurityContextRepository(authenticationManager);
    }

    @Bean
    ReactiveAuthenticationManager jwtAuthenticationManager(SecretKey jwtSecretKey) {
        return authentication -> {
            String token = authentication.getCredentials().toString();
            try {
                Claims claims = Jwts.parser()
                        .verifyWith(jwtSecretKey)
                        .build()
                        .parseSignedClaims(token)
                        .getPayload();

                @SuppressWarnings("unchecked")
                List<String> roles = claims.get("roles", List.class);
                List<SimpleGrantedAuthority> authorities = roles == null ? List.of()
                        : roles.stream().map(role -> role.startsWith("ROLE_")
                                ? new SimpleGrantedAuthority(role)
                                : new SimpleGrantedAuthority("ROLE_" + role)).toList();

                return Mono.just(new UsernamePasswordAuthenticationToken(claims.getSubject(), token, authorities));
            } catch (Exception exception) {
                return Mono.empty();
            }
        };
    }

    private static final class JwtSecurityContextRepository implements ServerSecurityContextRepository {
        private final ReactiveAuthenticationManager authenticationManager;

        private JwtSecurityContextRepository(ReactiveAuthenticationManager authenticationManager) {
            this.authenticationManager = authenticationManager;
        }

        @Override
        public Mono<Void> save(ServerWebExchange exchange,
                               org.springframework.security.core.context.SecurityContext context) {
            return Mono.empty();
        }

        @Override
        public Mono<org.springframework.security.core.context.SecurityContext> load(ServerWebExchange exchange) {
            String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
            if (authorization == null || !authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
                return Mono.empty();
            }

            String token = authorization.substring(7).trim();
            if (token.isEmpty()) {
                return Mono.empty();
            }

            Authentication authentication = new UsernamePasswordAuthenticationToken(token, token);
            return authenticationManager.authenticate(authentication)
                    .map(org.springframework.security.core.context.SecurityContextImpl::new);
        }
    }
}
