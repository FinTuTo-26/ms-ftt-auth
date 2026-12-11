package com.fintuto.auth.controller;

import com.fintuto.auth.dtos.PageResponseDTO;
import com.fintuto.auth.dtos.userDTO.ConfiguracionUsuarioRequestDTO;
import com.fintuto.auth.dtos.userDTO.PerfilFinancieroRequestDTO;
import com.fintuto.auth.dtos.userDTO.UserProfileResponseDTO;
import com.fintuto.auth.exception.ApiException;
import com.fintuto.auth.exception.GlobalExceptionHandler;
import com.fintuto.auth.service.UserProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserProfileService userProfileService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userProfileService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private UserProfileResponseDTO profile() {
        return UserProfileResponseDTO.builder()
                .idUsuario(7L)
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .rol("estudiante")
                .fechaRegistro(LocalDate.of(2026, 1, 1))
                .plan("Premium")
                .estadoSuscripcion("Activa")
                .build();
    }

    @Test
    void getMiPerfilRetornaOk() throws Exception {
        when(userProfileService.getProfile(7L)).thenReturn(profile());

        mockMvc.perform(get("/api/v1/auth/users/me").requestAttr("idUsuario", 7L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.idUsuario").value(7))
                .andExpect(jsonPath("$.data.correo").value("ana@test.com"));
    }

    @Test
    void getMiPerfilInexistenteRetornaNotFound() throws Exception {
        when(userProfileService.getProfile(99L)).thenThrow(ApiException.notFound("Usuario no encontrado"));

        mockMvc.perform(get("/api/v1/auth/users/me").requestAttr("idUsuario", 99L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Usuario no encontrado"));
    }

    @Test
    void actualizarPerfilFinancieroRetornaOk() throws Exception {
        when(userProfileService.upsertPerfilFinanciero(eq(7L), any(PerfilFinancieroRequestDTO.class)))
                .thenReturn(profile());

        mockMvc.perform(put("/api/v1/auth/users/perfil-financiero")
                        .requestAttr("idUsuario", 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nivelConocimiento":"intermedio","nivelIngresos":"medio","objetivo":"ahorrar"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(userProfileService).upsertPerfilFinanciero(eq(7L), any(PerfilFinancieroRequestDTO.class));
    }

    @Test
    void actualizarPerfilFinancieroInvalidoRetornaBadRequest() throws Exception {
        mockMvc.perform(put("/api/v1/auth/users/perfil-financiero")
                        .requestAttr("idUsuario", 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nivelConocimiento":"","nivelIngresos":"","objetivo":null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verify(userProfileService, never()).upsertPerfilFinanciero(anyLong(), any());
    }

    @Test
    void actualizarConfiguracionRetornaOk() throws Exception {
        when(userProfileService.updateConfiguracion(eq(7L), any(ConfiguracionUsuarioRequestDTO.class)))
                .thenReturn(profile());

        mockMvc.perform(put("/api/v1/auth/users/configuracion")
                        .requestAttr("idUsuario", 7L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"notifLogros":false,"notifRecordatorios":true,"notifMarketing":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void listarUsuariosRetornaPagina() throws Exception {
        PageResponseDTO<UserProfileResponseDTO> page = PageResponseDTO.<UserProfileResponseDTO>builder()
                .content(List.of(profile()))
                .page(0)
                .size(10)
                .totalElements(1L)
                .totalPages(1)
                .last(true)
                .build();
        when(userProfileService.listUsers(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/v1/auth/users")
                        .requestAttr("idUsuario", 1L)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].correo").value("ana@test.com"));
    }
}
