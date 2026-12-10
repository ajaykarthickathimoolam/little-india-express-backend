package com.littleindiaexpress.identity.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AccessTokenIssuer {

    String createAccessToken(UUID userId, List<String> roles, List<String> permissions, Instant issuedAt);

    long accessTokenSeconds();

    int refreshTokenDays();
}
