package com.littleindiaexpress.identity.api.controller;

import com.littleindiaexpress.identity.api.request.LoginRequest;
import com.littleindiaexpress.identity.api.request.RefreshRequest;
import com.littleindiaexpress.identity.api.request.RegisterRequest;
import com.littleindiaexpress.identity.application.command.LoginCommand;
import com.littleindiaexpress.identity.application.command.RegisterCommand;
import com.littleindiaexpress.identity.application.dto.AuthResponse;
import com.littleindiaexpress.identity.application.port.in.AuthenticateUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthenticateUseCase authenticate;

    public AuthController(AuthenticateUseCase authenticate) {
        this.authenticate = authenticate;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authenticate.register(new RegisterCommand(
                request.fullName(),
                request.email(),
                request.phone(),
                request.password()
        ));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authenticate.login(new LoginCommand(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authenticate.refresh(request.refreshToken());
    }
}
