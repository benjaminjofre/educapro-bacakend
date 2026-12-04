package com.example.backendeduca.validation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RutValidatorTest {

    @Test
    void runsValidos() {
        assertTrue(RutValidator.esValido("111111111"));   // 11.111.111-1
        assertTrue(RutValidator.esValido("123456785"));   // 12.345.678-5
        assertTrue(RutValidator.esValido("190110222"));   // 19.011.022-2
        assertTrue(RutValidator.esValido("20000003K"));   // dígito verificador K
        assertTrue(RutValidator.esValido("20000003k"));   // K minúscula
        assertTrue(RutValidator.esValido("200000080"));   // dígito verificador 0
        assertTrue(RutValidator.esValido("10000017"));    // 1.000.001-7 (8 caracteres)
    }

    @Test
    void digitoVerificadorIncorrecto() {
        assertFalse(RutValidator.esValido("123456789"));
        assertFalse(RutValidator.esValido("19011022K"));  // ejemplo del enunciado: su DV real es 2
    }

    @Test
    void formatoIncorrecto() {
        assertFalse(RutValidator.esValido("12.345.678-5"));  // con puntos y guion
        assertFalse(RutValidator.esValido("12345678-5"));    // con guion
        assertFalse(RutValidator.esValido("12345"));         // muy corto (< 7)
        assertFalse(RutValidator.esValido("1234567890"));    // muy largo (> 9)
        assertFalse(RutValidator.esValido("ABCDEFGH1"));
        assertFalse(RutValidator.esValido(null));
    }

    @Test
    void calcularDv_casosEspeciales0yK() {
        assertEquals('K', RutValidator.calcularDv("20000003"));
        assertEquals('0', RutValidator.calcularDv("20000008"));
        assertEquals('1', RutValidator.calcularDv("11111111"));
    }
}
