package com.reservahub.auth;

import com.reservahub.auth.AuthDtos.AuthResponse;
import com.reservahub.auth.AuthDtos.LoginRequest;
import com.reservahub.auth.AuthDtos.RegisterRequest;
import com.reservahub.auth.AuthDtos.UserInfo;
import com.reservahub.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Devuelve el usuario del token. El frontend lo usa para restaurar la sesión al recargar. */
    @GetMapping("/me")
    public UserInfo me(@AuthenticationPrincipal User user) {
        return AuthService.toInfo(user);
    }
}
