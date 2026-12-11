package com.fintuto.auth.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final JwtService jwtService =
            new JwtService("FinTuToSuperSecretKeyParaFirmarTokensJWT2026Seguro!", 60);

    @Test
    void generarYValidarTokenContieneClaims() {
        String token = jwtService.generateToken("ana@test.com", 7L, "administrador", "Premium");

        assertNotNull(token);
        assertTrue(jwtService.isValid(token));
        assertEquals("ana@test.com", jwtService.extractUsername(token));
        assertEquals(7L, jwtService.extractIdUsuario(token));
        assertEquals("administrador", jwtService.extractRol(token));
        assertEquals("Premium", jwtService.extractPlan(token));
    }

    @Test
    void tokenInvalidoRetornaFalso() {
        assertFalse(jwtService.isValid("token.invalido.falso"));
    }

    @Test
    void tokenFirmadoConOtraClaveEsInvalido() {
        JwtService otroServicio =
                new JwtService("OtraClaveSuperSecretaDiferenteParaFirmar2026Segura!!", 60);
        String token = otroServicio.generateToken("x@test.com", 1L, "estudiante", "Free");

        assertFalse(jwtService.isValid(token));
    }
}
