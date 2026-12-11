package edu.tecmm.ksllg.crudspringboot.dto;

import java.util.Set;

import edu.tecmm.ksllg.crudspringboot.model.RoleName;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Ejemplo: { "roles": ["ROLE_USER", "ROLE_ADMIN"] } */
public record UpdateRolesRequest(
        @NotEmpty(message = "Debe indicar al menos un rol")
        Set<@NotNull(message = "El rol no puede ser nulo") RoleName> roles) {
}
