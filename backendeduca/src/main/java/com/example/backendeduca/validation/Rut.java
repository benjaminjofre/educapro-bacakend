package com.example.backendeduca.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * Valida un RUN chileno sin puntos ni guion (ej: 19011022K):
 * 7 a 9 caracteres y dígito verificador correcto (módulo 11).
 * Un valor nulo se considera válido: combinar con @NotBlank si es requerido.
 */
@Documented
@Constraint(validatedBy = RutValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Rut {
    String message() default "RUN inválido (sin puntos ni guion, ej: 19011022K)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
