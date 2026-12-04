package com.example.backendeduca.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = RutValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Rut {
    String message() default "RUN inválido (sin puntos ni guion, ej: 19011022K)";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
