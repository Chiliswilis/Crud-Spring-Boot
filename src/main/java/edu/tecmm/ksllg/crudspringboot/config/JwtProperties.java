package edu.tecmm.ksllg.crudspringboot.config;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Propiedades app.jwt.* de application.properties.
 *
 * @param secret     clave HMAC (mínimo 32 bytes = 256 bits para HS256)
 * @param issuer     emisor que se escribe y se valida en cada token
 * @param expiration tiempo de vida del token (p. ej. 60m, 2h)
 */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, String issuer, Duration expiration) {

    public JwtProperties {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "app.jwt.secret debe tener al menos 32 bytes (defínelo con la variable JWT_SECRET)");
        }
        if (issuer == null || issuer.isBlank()) {
            issuer = "crudspringboot";
        }
        if (expiration == null || expiration.isNegative() || expiration.isZero()) {
            expiration = Duration.ofHours(1);
        }
    }
}
