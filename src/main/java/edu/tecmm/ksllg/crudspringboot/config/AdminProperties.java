package edu.tecmm.ksllg.crudspringboot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Propiedades app.admin.*: datos del administrador que se crea al arrancar. */
@ConfigurationProperties(prefix = "app.admin")
public record AdminProperties(String username, String email, String password) {
}
