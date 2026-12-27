package com.tomato.config;

import com.tomato.filter.JwtAuthenticationFilter;
import com.tomato.filter.RateLimitFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimitFilter rateLimitFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authorizeHttpRequests(auth -> auth

                        // Public endpoints
                        .requestMatchers(
                                "/api/health",
                                "/api/eval/actors"
                        ).permitAll()

                        // Customer operations
                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/orders"
                        ).hasAnyRole("CUSTOMER", "ADMIN")

                        // Restaurant and rider can update order status
                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/orders/*/status"
                        ).hasAnyRole("RESTAURANT", "RIDER", "ADMIN")

                        // Rider operations
                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/riders/*/location"
                        ).hasAnyRole("RIDER", "ADMIN")

                        .requestMatchers(
                                org.springframework.http.HttpMethod.GET,
                                "/api/riders/*/offers"
                        ).hasAnyRole("RIDER", "ADMIN")

                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/riders/*/offers/*/accept"
                        ).hasAnyRole("RIDER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/payments/webhook"
                        ).permitAll()

                        .requestMatchers(
                                "/docs",
                                "/docs/**",
                                "/swagger-ui/**",
                                "/v3/api-docs/**"
                        ).permitAll()

                        // All remaining endpoints require authentication
                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        rateLimitFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}