package com.instanttutor.controller;

import com.instanttutor.dto.LoginRequest;
import com.instanttutor.dto.RegisterRequest;
import com.instanttutor.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;

    @PostMapping("/register")
    public Object register(@Valid @RequestBody RegisterRequest request) { return auth.register(request); }

    @PostMapping("/login")
    public Object login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }
}

