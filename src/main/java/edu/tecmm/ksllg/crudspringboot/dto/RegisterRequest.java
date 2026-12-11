package edu.tecmm.ksllg.crudspringboot.dto;

import edu.tecmm.ksllg.crudspringboot.validation.MaxUtf8Bytes;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Size(min = 3, max = 50, message = "El usuario debe tener entre 3 y 50 caracteres")
        @Pattern(regexp = "^[A-Za-z0-9._-]+$",
                message = "El usuario solo puede contener letras, números, punto, guion y guion bajo")
        String username,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no tiene un formato válido")
        @Size(max = 120, message = "El email no puede superar 120 caracteres")
        String email,

        // BCrypt rechaza contraseñas de más de 72 BYTES (una "ñ" ocupa 2 bytes, un emoji 4).
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
        @MaxUtf8Bytes(value = 72, message = "La contraseña no puede superar 72 bytes (acentos y emojis ocupan más de 1)")
        String password) {
}
