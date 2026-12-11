package edu.tecmm.ksllg.crudspringboot.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.tecmm.ksllg.crudspringboot.dto.AuthResponse;
import edu.tecmm.ksllg.crudspringboot.dto.LoginRequest;
import edu.tecmm.ksllg.crudspringboot.dto.RegisterRequest;
import edu.tecmm.ksllg.crudspringboot.dto.UserResponse;
import edu.tecmm.ksllg.crudspringboot.service.AuthService;
import edu.tecmm.ksllg.crudspringboot.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Rutas públicas: POST /register y POST /login.
 * Ruta autenticada: GET /me (datos del usuario dueño del token).
 */
@RestController
@RequestMapping("/api/v0/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        // El registro público siempre asigna ROLE_USER; un ADMIN puede cambiar roles después.
        UserResponse created = userService.registerUser(request);
        return ResponseEntity.created(URI.create("/api/v0/users/" + created.id())).body(created);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        return userService.getUserByUsername(authentication.getName());
    }
}
