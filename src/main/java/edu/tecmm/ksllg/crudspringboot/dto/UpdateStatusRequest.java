package edu.tecmm.ksllg.crudspringboot.dto;

import jakarta.validation.constraints.NotNull;

/** Ejemplo: { "enabled": false } */
public record UpdateStatusRequest(
        @NotNull(message = "El campo enabled es obligatorio") Boolean enabled) {
}
