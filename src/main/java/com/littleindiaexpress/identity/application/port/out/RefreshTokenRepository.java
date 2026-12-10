package com.littleindiaexpress.identity.application.port.out;

import com.littleindiaexpress.identity.domain.model.RefreshToken;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

    void save(RefreshToken token);

    Optional<RefreshToken> findByHash(String tokenHash);

    void revoke(UUID id, Instant revokedAt);
}
