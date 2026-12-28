package com.littleindiaexpress.identity.infrastructure.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.littleindiaexpress.identity.application.port.out.PasswordHasher;
import com.littleindiaexpress.shared.infrastructure.web.ApiError;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

@Configuration
public class SecurityConfiguration {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public PasswordHasher passwordHasher(PasswordEncoder passwordEncoder) {
        return new PasswordHasher() {
            @Override
            public String hash(String rawPassword) {
                return passwordEncoder.encode(rawPassword);
            }

            @Override
            public boolean matches(String rawPassword, String passwordHash) {
                return passwordEncoder.matches(rawPassword, passwordHash);
            }
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtTokenProvider tokenProvider,
            ObjectMapper objectMapper
    ) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .anonymous(anonymous -> anonymous.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, exception) ->
                                write(response, objectMapper, 401, "UNAUTHORIZED", "Sign in is required"))
                        .accessDeniedHandler((request, response, exception) ->
                                write(response, objectMapper, 403, "FORBIDDEN", "You do not have access to this action"))
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/health", "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/inventory/variants/*/availability",
                                "/api/v1/inventory/availability",
                                "/api/v1/catalogue/**",
                                "/api/v1/pricing/prices",
                                "/api/v1/offers/active",
                                "/api/v1/offers/banners/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/inventory/**")
                                .hasAnyAuthority("ROLE_ADMIN", "INVENTORY_WRITE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/deliveries/fulfilments/**")
                                .hasAnyAuthority("ROLE_ADMIN", "DELIVERY_MANAGE")
                        .requestMatchers(HttpMethod.POST, "/api/v1/admin/deliveries/*/assign",
                                "/api/v1/admin/deliveries/*/otp/store-code")
                                .hasAnyAuthority("ROLE_ADMIN", "DELIVERY_MANAGE")
                        .requestMatchers("/api/v1/admin/deliveries", "/api/v1/admin/deliveries/**")
                                .hasAnyAuthority("ROLE_ADMIN", "DELIVERY_MANAGE", "DELIVERY_OPERATE")
                        .requestMatchers("/api/v1/admin/staff", "/api/v1/admin/staff/**")
                                .hasAnyAuthority("ROLE_ADMIN", "STAFF_MANAGE")
                        .requestMatchers("/api/v1/admin/orders", "/api/v1/admin/orders/**")
                                .hasAnyAuthority("ROLE_ADMIN", "ORDER_MANAGE")
                        .requestMatchers("/api/v1/admin/fulfilments", "/api/v1/admin/fulfilments/**")
                                .hasAnyAuthority("ROLE_ADMIN", "FULFILMENT_MANAGE")
                        .requestMatchers("/api/v1/admin/payments", "/api/v1/admin/payments/**",
                                "/api/v1/admin/cod", "/api/v1/admin/cod/**")
                                .hasAnyAuthority("ROLE_ADMIN", "PAYMENT_MANAGE")
                        .requestMatchers("/api/v1/admin/products", "/api/v1/admin/products/**",
                                "/api/v1/admin/categories", "/api/v1/admin/categories/**",
                                "/api/v1/admin/import", "/api/v1/admin/import/**")
                                .hasAnyAuthority("ROLE_ADMIN", "CATALOGUE_WRITE")
                        .requestMatchers("/api/v1/admin/notifications", "/api/v1/admin/notifications/**")
                                .hasAnyAuthority("ROLE_ADMIN", "NOTIFICATION_READ")
                        .requestMatchers("/api/v1/admin/audit", "/api/v1/admin/audit/**")
                                .hasAnyAuthority("ROLE_ADMIN", "AUDIT_READ")
                        .requestMatchers("/api/v1/admin/reports", "/api/v1/admin/reports/**")
                                .hasAnyAuthority("ROLE_ADMIN", "REPORT_READ")
                        .requestMatchers("/api/v1/admin/customers", "/api/v1/admin/customers/**")
                                .hasAnyAuthority("ROLE_ADMIN", "CUSTOMER_READ")
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/v1/**").authenticated()
                        .anyRequest().permitAll()
                )
                .addFilterBefore(new JwtAuthenticationFilter(tokenProvider), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private static void write(
            HttpServletResponse response,
            ObjectMapper objectMapper,
            int status,
            String code,
            String message
    ) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getOutputStream(), new ApiError(code, message));
    }
}
