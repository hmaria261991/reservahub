package com.reservahub.auth;

import com.reservahub.auth.AuthDtos.AuthResponse;
import com.reservahub.auth.AuthDtos.LoginRequest;
import com.reservahub.auth.AuthDtos.RegisterRequest;
import com.reservahub.auth.AuthDtos.UserInfo;
import com.reservahub.common.Exceptions.ConflictException;
import com.reservahub.security.JwtService;
import com.reservahub.user.Role;
import com.reservahub.user.User;
import com.reservahub.user.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Ya existe una cuenta con ese email");
        }
        // Todo registro público es USER. Los ADMIN se crean por otra vía (seed / panel).
        User user = users.save(new User(req.fullName().trim(), email,
                passwordEncoder.encode(req.password()), Role.USER));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPassword()))
                // Mismo mensaje para "no existe" y "contraseña mala": no revelamos qué emails existen
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));
        return toResponse(user);
    }

    public static UserInfo toInfo(User u) {
        return new UserInfo(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name());
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), jwtService.expiresAt(), toInfo(user));
    }
}
