package com.reservahub.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 100) String fullName,
            @NotBlank(message = "El email es obligatorio")
            @Email(message = "Email no válido") String email,
            @NotBlank(message = "La contraseña es obligatoria")
            @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String password) {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {
    }

    public record UserInfo(Long id, String fullName, String email, String role) {
    }

    public record AuthResponse(String token, Instant expiresAt, UserInfo user) {
    }
}
