package com.instanttutor.service;

import com.instanttutor.domain.Role;
import com.instanttutor.domain.User;
import com.instanttutor.dto.LoginRequest;
import com.instanttutor.dto.RegisterRequest;
import com.instanttutor.repository.UserRepository;
import com.instanttutor.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwt;

    @Transactional
    public Map<String, Object> register(RegisterRequest request) {
        if (request.role() == Role.ADMIN) throw new IllegalArgumentException("Administrator registration is not allowed");
        if (users.findByEmail(request.email().toLowerCase()).isPresent())
            throw new IllegalArgumentException("Email is already registered");

        User user = new User();
        user.setName(request.name().trim());
        user.setEmail(request.email().trim().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        users.save(user);
        return Map.of("token", jwt.generateToken(user), "role", user.getRole().name(), "name", user.getName());
    }

    public Map<String, Object> login(LoginRequest request) {
        User user = users.findByEmail(request.email().trim().toLowerCase())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash()))
            throw new IllegalArgumentException("Invalid email or password");
        if (!user.isEnabled()) throw new IllegalArgumentException("Account is disabled");
        return Map.of("token", jwt.generateToken(user), "role", user.getRole().name(), "name", user.getName());
    }
}

