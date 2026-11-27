package com.finvest.backend.web;

import com.finvest.backend.security.CurrentUserService;
import com.finvest.backend.service.UserService;
import com.finvest.backend.web.dto.Dto.*;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {
    private final UserService users;
    private final CurrentUserService current;

    public AuthController(UserService users, CurrentUserService current) {
        this.users = users;
        this.current = current;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return users.login(req);
    }

    @GetMapping("/auth/me")
    public UserView me() {
        return users.view(current.require());
    }

    @PutMapping("/auth/me")
    public UserView updateMe(@Valid @RequestBody UpdateMeRequest req) {
        return users.updateMe(current.require(), req);
    }

    @PostMapping("/auth/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest req) {
        users.changePassword(current.require(), req);
        return ResponseEntity.noContent().build();
    }
}
