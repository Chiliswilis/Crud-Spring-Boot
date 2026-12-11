package edu.tecmm.ksllg.crudspringboot.dto;

/**
 * Respuesta del login. El cliente debe enviar el token en cada petición protegida:
 * Authorization: Bearer &lt;accessToken&gt;
 */
public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {

    public static AuthResponse bearer(String accessToken, long expiresInSeconds, UserResponse user) {
        return new AuthResponse(accessToken, "Bearer", expiresInSeconds, user);
    }
}
