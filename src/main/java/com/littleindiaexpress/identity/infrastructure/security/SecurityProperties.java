package com.littleindiaexpress.identity.infrastructure.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "lie.security")
public record SecurityProperties(String jwtSecret, int accessTokenMinutes, int refreshTokenDays) {
}
