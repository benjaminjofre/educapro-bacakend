package com.example.backendeduca.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RutValidator implements ConstraintValidator<Rut, String> {
    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        return value == null || value.isEmpty() || esValido(value);
    }

    public static boolean esValido(String run) {
        if (run == null || !run.matches("^[0-9]{6,8}[0-9Kk]$")) return false;
        String cuerpo = run.substring(0, run.length() - 1);
        char dv = Character.toUpperCase(run.charAt(run.length() - 1));
        return dv == calcularDv(cuerpo);
    }

    public static char calcularDv(String cuerpo) {
        int suma = 0;
        int factor = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * factor;
            factor = factor == 7 ? 2 : factor + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) return '0';
        if (resto == 10) return 'K';
        return (char) ('0' + resto);
    }
}
