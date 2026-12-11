package com.fintuto.auth.filter;

import com.fintuto.auth.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtValidationFilterTest {

    private static final String SECRET = "ClaveSuperSecretaParaTestsJWT2026ConLongitudSuficiente!!";

    private JwtService jwtService;
    private JwtValidationFilter filter;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(SECRET, 60);
        ObjectMapper objectMapper = JsonMapper.builder().build();
        filter = new JwtValidationFilter(jwtService, objectMapper);
    }

    private MockHttpServletRequest request(String method, String uri) {
        return new MockHttpServletRequest(method, uri);
    }

    @Test
    void rutaPublicaNoRequiereToken() throws Exception {
        MockHttpServletRequest request = request("POST", "/api/v1/auth/login");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals(200, response.getStatus());
    }

    @Test
    void prefijoPublicoActuatorNoRequiereToken() throws Exception {
        MockHttpServletRequest request = request("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals(200, response.getStatus());
    }

    @Test
    void tokenAusenteRetornaUnauthorized() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/v1/auth/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Token de autorización"));
    }

    @Test
    void headerConFormatoInvalidoRetornaUnauthorized() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/v1/auth/users/me");
        request.addHeader("Authorization", "Token abc.def.ghi");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Token de autorización"));
    }

    @Test
    void tokenInvalidoRetornaUnauthorized() throws Exception {
        MockHttpServletRequest request = request("GET", "/api/v1/auth/users/me");
        request.addHeader("Authorization", "Bearer token.invalido.falso");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(chain.getRequest());
        assertEquals(401, response.getStatus());
        assertTrue(response.getContentAsString().contains("Token inválido o expirado"));
    }

    @Test
    void tokenValidoPropagaClaimsYContinuaCadena() throws Exception {
        String token = jwtService.generateToken("ana@test.com", 7L, "administrador", "Premium");
        MockHttpServletRequest request = request("GET", "/api/v1/auth/users/me");
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNotNull(chain.getRequest());
        assertEquals("ana@test.com", request.getAttribute("correo"));
        assertEquals(7L, ((Number) request.getAttribute("idUsuario")).longValue());
        assertEquals("administrador", request.getAttribute("rol"));
        assertEquals("Premium", request.getAttribute("plan"));
        assertEquals(200, response.getStatus());
    }
}
