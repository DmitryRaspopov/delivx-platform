package io.delivx.authservice.controllers;

import io.delivx.authservice.dtos.response.UserResponse;
import io.delivx.authservice.security.JwtService;
import io.delivx.authservice.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService service;

    @GetMapping("/me")
    public ResponseEntity<UserResponse> get(@AuthenticationPrincipal JwtService.JwtClaims claims) {
        return ResponseEntity.ok(service.getUserById(claims.userId()));
    }
}
