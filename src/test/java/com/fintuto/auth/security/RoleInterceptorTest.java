package com.fintuto.auth.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleInterceptorTest {

    private RoleInterceptor interceptor;

    static class SecuredController {

        @RequireRole({"administrador"})
        public void adminOnly() {
        }

        public void open() {
        }
    }

    @RequireRole({"administrador"})
    static class AdminController {

        public void anyMethod() {
        }
    }

    @BeforeEach
    void setUp() {
        interceptor = new RoleInterceptor(JsonMapper.builder().build());
    }

    private HandlerMethod handler(Class<?> type, String methodName) throws Exception {
        Object instance = type.getDeclaredConstructor().newInstance();
        return new HandlerMethod(instance, type.getMethod(methodName));
    }

    @Test
    void metodoSinAnotacionPermiteAcceso() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/users/me");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, handler(SecuredController.class, "open"));

        assertTrue(allowed);
        assertEquals(200, response.getStatus());
    }

    @Test
    void handlerNoEsHandlerMethodPermiteAcceso() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/x");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response, new Object());

        assertTrue(allowed);
        assertEquals(200, response.getStatus());
    }

    @Test
    void rolPermitidoContinua() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/users");
        request.setAttribute("rol", "administrador");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response,
                handler(SecuredController.class, "adminOnly"));

        assertTrue(allowed);
        assertEquals(200, response.getStatus());
    }

    @Test
    void rolNoPermitidoRetornaForbidden() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/users");
        request.setAttribute("rol", "estudiante");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response,
                handler(SecuredController.class, "adminOnly"));

        assertFalse(allowed);
        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("No tiene permisos"));
    }

    @Test
    void rolAusenteRetornaForbidden() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/users");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response,
                handler(SecuredController.class, "adminOnly"));

        assertFalse(allowed);
        assertEquals(403, response.getStatus());
    }

    @Test
    void anotacionANivelDeClaseSeAplica() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/auth/users");
        request.setAttribute("rol", "estudiante");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = interceptor.preHandle(request, response,
                handler(AdminController.class, "anyMethod"));

        assertFalse(allowed);
        assertEquals(403, response.getStatus());
    }
}
