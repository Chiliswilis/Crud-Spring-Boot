package edu.tecmm.ksllg.crudspringboot.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import edu.tecmm.ksllg.crudspringboot.dto.UpdateRolesRequest;
import edu.tecmm.ksllg.crudspringboot.dto.UpdateStatusRequest;
import edu.tecmm.ksllg.crudspringboot.dto.UserResponse;
import edu.tecmm.ksllg.crudspringboot.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Administración de usuarios. Todas las rutas requieren ROLE_ADMIN (ver SecurityConfig). */
@RestController
@RequestMapping("/api/v0/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/all")
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers();
    }

    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable("id") Long id) {
        return userService.getUserById(id);
    }

    @PutMapping("/{id}/roles")
    public UserResponse updateRoles(@PathVariable("id") Long id,
            @Valid @RequestBody UpdateRolesRequest request,
            Authentication authentication) {
        return userService.updateRoles(id, request.roles(), authentication.getName());
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateStatus(@PathVariable("id") Long id,
            @Valid @RequestBody UpdateStatusRequest request,
            Authentication authentication) {
        return userService.updateStatus(id, request.enabled(), authentication.getName());
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable("id") Long id, Authentication authentication) {
        userService.deleteUser(id, authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
