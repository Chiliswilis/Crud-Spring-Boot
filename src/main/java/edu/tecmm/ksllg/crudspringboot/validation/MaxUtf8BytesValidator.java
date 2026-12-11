package edu.tecmm.ksllg.crudspringboot.validation;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MaxUtf8BytesValidator implements ConstraintValidator<MaxUtf8Bytes, String> {

    private int maxBytes;

    @Override
    public void initialize(MaxUtf8Bytes annotation) {
        this.maxBytes = annotation.value();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // null lo valida @NotBlank; aquí solo se mide la longitud.
        return value == null || value.getBytes(StandardCharsets.UTF_8).length <= maxBytes;
    }
}
