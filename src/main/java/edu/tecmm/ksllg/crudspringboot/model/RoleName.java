package edu.tecmm.ksllg.crudspringboot.model;

/**
 * Roles disponibles en el sistema.
 * El prefijo ROLE_ es la convención de Spring Security para que funcionen
 * hasRole("ADMIN") / hasAnyRole("USER", "ADMIN").
 */
public enum RoleName {
    ROLE_USER,
    ROLE_ADMIN
}
