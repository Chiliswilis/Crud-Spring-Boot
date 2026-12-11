package edu.tecmm.ksllg.crudspringboot.util;

import java.util.Locale;

/**
 * Normaliza usuario y email (sin espacios y en minúsculas) para que "Admin" y "admin"
 * se consideren el mismo usuario. Se usa en registro, login, carga de usuario e inicialización.
 */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String normalize(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
