package edu.tecmm.ksllg.crudspringboot.dto;

import java.time.Instant;
import java.util.Set;
import java.util.TreeSet;

import edu.tecmm.ksllg.crudspringboot.model.RoleName;
import edu.tecmm.ksllg.crudspringboot.model.User;

/** Representación pública de un usuario: nunca incluye la contraseña. */
public record UserResponse(
        Long id,
        String username,
        String email,
        boolean enabled,
        Set<RoleName> roles,
        Instant createdAt) {

    public static UserResponse from(User user) {
        Set<RoleName> roles = new TreeSet<>();
        user.getRoles().forEach(role -> roles.add(role.getName()));
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.isEnabled(),
                roles,
                user.getCreatedAt());
    }
}
