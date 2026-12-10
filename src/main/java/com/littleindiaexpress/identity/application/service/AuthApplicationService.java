package com.littleindiaexpress.identity.application.service;

import com.littleindiaexpress.customer.application.port.in.CreateCustomerProfileCommand;
import com.littleindiaexpress.customer.application.port.in.CreateCustomerProfileUseCase;
import com.littleindiaexpress.identity.application.command.LoginCommand;
import com.littleindiaexpress.identity.application.command.RegisterCommand;
import com.littleindiaexpress.identity.application.dto.AuthResponse;
import com.littleindiaexpress.identity.application.port.in.AuthenticateUseCase;
import com.littleindiaexpress.identity.application.port.out.AccessTokenIssuer;
import com.littleindiaexpress.identity.application.port.out.PasswordHasher;
import com.littleindiaexpress.identity.application.port.out.RefreshTokenRepository;
import com.littleindiaexpress.identity.application.port.out.UserRepository;
import com.littleindiaexpress.identity.domain.exception.EmailAlreadyRegisteredException;
import com.littleindiaexpress.identity.domain.exception.InvalidCredentialsException;
import com.littleindiaexpress.identity.domain.exception.InvalidRefreshTokenException;
import com.littleindiaexpress.identity.domain.model.EmailAddress;
import com.littleindiaexpress.identity.domain.model.RefreshToken;
import com.littleindiaexpress.identity.domain.model.UserAccount;
import com.littleindiaexpress.identity.domain.policy.PasswordPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class AuthApplicationService implements AuthenticateUseCase {

    private static final String CUSTOMER_ROLE = "CUSTOMER";

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordHasher passwordHasher;
    private final PasswordPolicy passwordPolicy = new PasswordPolicy();
    private final CreateCustomerProfileUseCase customerProfiles;
    private final AccessTokenIssuer tokenIssuer;
    private final Clock clock;

    public AuthApplicationService(
            UserRepository users,
            RefreshTokenRepository refreshTokens,
            PasswordHasher passwordHasher,
            CreateCustomerProfileUseCase customerProfiles,
            AccessTokenIssuer tokenIssuer,
            Clock clock
    ) {
        this.users = users;
        this.refreshTokens = refreshTokens;
        this.passwordHasher = passwordHasher;
        this.customerProfiles = customerProfiles;
        this.tokenIssuer = tokenIssuer;
        this.clock = clock;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterCommand command) {
        passwordPolicy.check(command.password());
        EmailAddress email = EmailAddress.of(command.email());
        if (users.findByEmail(email.value()).isPresent()) {
            throw new EmailAlreadyRegisteredException(email.value());
        }
        UserAccount user = UserAccount.register(UUID.randomUUID(), email, passwordHasher.hash(command.password()));
        users.save(user);
        users.assignRole(user.id(), CUSTOMER_ROLE);
        customerProfiles.create(new CreateCustomerProfileCommand(
                user.id(),
                command.fullName(),
                email.value(),
                command.phone()
        ));
        return issueTokens(user.id(), users.rolesFor(user.id()));
    }

    @Override
    @Transactional
    public AuthResponse login(LoginCommand command) {
        EmailAddress email = EmailAddress.of(command.email());
        UserAccount user = users.findByEmail(email.value()).orElseThrow(InvalidCredentialsException::new);
        if (!passwordHasher.matches(command.password(), user.passwordHash())) {
            throw new InvalidCredentialsException();
        }
        return issueTokens(user.id(), users.rolesFor(user.id()));
    }

    @Override
    @Transactional
    public AuthResponse refresh(String rawRefreshToken) {
        RefreshToken stored = refreshTokens.findByHash(sha256(rawRefreshToken))
                .filter(token -> token.isActive(clock.instant()))
                .orElseThrow(InvalidRefreshTokenException::new);
        refreshTokens.revoke(stored.id(), clock.instant());
        return issueTokens(stored.userId(), users.rolesFor(stored.userId()));
    }

    private AuthResponse issueTokens(UUID userId, List<String> roles) {
        Instant now = clock.instant();
        String rawRefreshToken = UUID.randomUUID().toString() + UUID.randomUUID();
        Instant refreshExpiry = now.plus(Duration.ofDays(tokenIssuer.refreshTokenDays()));
        refreshTokens.save(new RefreshToken(UUID.randomUUID(), userId, sha256(rawRefreshToken), refreshExpiry, null));
        return new AuthResponse(
                tokenIssuer.createAccessToken(userId, roles, users.permissionsFor(userId), now),
                rawRefreshToken,
                "Bearer",
                tokenIssuer.accessTokenSeconds()
        );
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
