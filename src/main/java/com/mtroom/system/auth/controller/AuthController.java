package com.mtroom.system.auth.controller;

import com.mtroom.system.auth.dto.LoginRequest;
import com.mtroom.system.auth.dto.LoginResponse;
import com.mtroom.system.auth.dto.RegisterRequest;
import com.mtroom.system.auth.service.AuthService;
import com.mtroom.system.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<Map<String, Long>> register(@Valid @RequestBody RegisterRequest req) {
        return ApiResponse.success(Map.of("userId", authService.register(req)));
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ApiResponse.success(authService.login(req));
    }

    @GetMapping("/me")
    public ApiResponse<LoginResponse.UserInfo> me(Authentication authentication) {
        return ApiResponse.success(authService.me(authentication.getName()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout() {
        return ApiResponse.success();
    }
}
