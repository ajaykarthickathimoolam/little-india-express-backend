package com.littleindiaexpress.identity.application.port.in;

import com.littleindiaexpress.identity.application.command.LoginCommand;
import com.littleindiaexpress.identity.application.command.RegisterCommand;
import com.littleindiaexpress.identity.application.dto.AuthResponse;

public interface AuthenticateUseCase {

    AuthResponse register(RegisterCommand command);

    AuthResponse login(LoginCommand command);

    AuthResponse refresh(String refreshToken);
}
