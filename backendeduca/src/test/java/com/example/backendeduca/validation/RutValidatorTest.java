package com.example.backendeduca.validation;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class RutValidatorTest {
    @Test
    void runsValidos() {
        assertTrue(RutValidator.esValido("111111111"));
        assertTrue(RutValidator.esValido("123456785"));
        assertTrue(RutValidator.esValido("190110222"));
        assertTrue(RutValidator.esValido("20000003K"));
        assertTrue(RutValidator.esValido("20000003k"));
        assertTrue(RutValidator.esValido("200000080"));
        assertTrue(RutValidator.esValido("10000017"));
    }

    @Test
    void digitoVerificadorIncorrecto() {
        assertFalse(RutValidator.esValido("123456789"));
        assertFalse(RutValidator.esValido("19011022K"));
    }

    @Test
    void formatoIncorrecto() {
        assertFalse(RutValidator.esValido("12.345.678-5"));
        assertFalse(RutValidator.esValido("12345678-5"));
        assertFalse(RutValidator.esValido("12345"));
        assertFalse(RutValidator.esValido("1234567890"));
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
