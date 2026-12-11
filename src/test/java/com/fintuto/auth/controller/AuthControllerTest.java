package com.fintuto.auth.controller;

import com.fintuto.auth.dtos.authDTO.AuthResponseDTO;
import com.fintuto.auth.dtos.authDTO.LoginRequestDTO;
import com.fintuto.auth.dtos.authDTO.RegisterRequestDTO;
import com.fintuto.auth.exception.ApiException;
import com.fintuto.auth.exception.GlobalExceptionHandler;
import com.fintuto.auth.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private AuthResponseDTO authResponse() {
        return AuthResponseDTO.builder()
                .token("tkn-123")
                .tokenType("Bearer")
                .idUsuario(1L)
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .rol("estudiante")
                .plan("Free")
                .build();
    }

    @Test
    void registerRetornaCreated() throws Exception {
        when(authService.register(any(RegisterRequestDTO.class))).thenReturn(authResponse());

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana Torres","correo":"ana@test.com","password":"password123"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Usuario registrado correctamente"))
                .andExpect(jsonPath("$.data.token").value("tkn-123"));
    }

    @Test
    void registerConDatosInvalidosRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","correo":"no-es-correo","password":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verify(authService, never()).register(any());
    }

    @Test
    void loginRetornaOk() throws Exception {
        when(authService.login(any(LoginRequestDTO.class))).thenReturn(authResponse());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@test.com","password":"password123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value("tkn-123"));
    }

    @Test
    void loginConCredencialesInvalidasRetornaUnauthorized() throws Exception {
        when(authService.login(any(LoginRequestDTO.class)))
                .thenThrow(ApiException.unauthorized("Credenciales inválidas"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@test.com","password":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Credenciales inválidas"));
    }

    @Test
    void loginConCuerpoMalFormadoRetornaBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ esto no es json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Cuerpo de la solicitud inválido o mal formado"));
    }

    @Test
    void loginConErrorInesperadoRetornaInternalServerError() throws Exception {
        when(authService.login(any(LoginRequestDTO.class))).thenThrow(new RuntimeException("boom"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@test.com","password":"password123"}
                                """))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message", containsString("Error interno del servidor")));
    }

    @Test
    void logoutUsaIdUsuarioDelRequestAttribute() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").requestAttr("idUsuario", 3L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(authService).logout(3L);
    }

    @Test
    void recoverPasswordRetornaOk() throws Exception {
        mockMvc.perform(post("/api/v1/auth/recover-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@test.com","nuevaPassword":"nueva12345"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void recoverPasswordUsuarioInexistenteRetornaNotFound() throws Exception {
        doThrow(ApiException.notFound("No existe un usuario con el correo indicado"))
                .when(authService).recoverPassword(any());

        mockMvc.perform(post("/api/v1/auth/recover-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"nadie@test.com","nuevaPassword":"nueva12345"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No existe un usuario con el correo indicado"));
    }
}
