package edu.tecmm.ksllg.crudspringboot.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Limita la longitud de un texto en BYTES UTF-8 (no en caracteres).
 * Necesario para contraseñas: BCrypt rechaza más de 72 bytes, y una "ñ" o un emoji
 * ocupan 2-4 bytes, por lo que @Size(max = 72) no es suficiente.
 */
@Documented
@Constraint(validatedBy = MaxUtf8BytesValidator.class)
@Target({ ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.METHOD })
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxUtf8Bytes {

    int value();

    String message() default "El texto supera el tamaño máximo permitido";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
