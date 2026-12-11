package com.fintuto.auth.service;

import com.fintuto.auth.dtos.PageResponseDTO;
import com.fintuto.auth.dtos.userDTO.ConfiguracionUsuarioRequestDTO;
import com.fintuto.auth.dtos.userDTO.PerfilFinancieroRequestDTO;
import com.fintuto.auth.dtos.userDTO.UserProfileResponseDTO;
import com.fintuto.auth.entity.ConfiguracionUsuario;
import com.fintuto.auth.entity.PerfilFinanciero;
import com.fintuto.auth.entity.Suscripcion;
import com.fintuto.auth.entity.Usuario;
import com.fintuto.auth.exception.ApiException;
import com.fintuto.auth.repository.ConfiguracionUsuarioRepository;
import com.fintuto.auth.repository.PerfilFinancieroRepository;
import com.fintuto.auth.repository.SuscripcionRepository;
import com.fintuto.auth.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDate;
import java.time.OffsetTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserProfileServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PerfilFinancieroRepository perfilFinancieroRepository;

    @Mock
    private ConfiguracionUsuarioRepository configuracionUsuarioRepository;

    @Mock
    private SuscripcionRepository suscripcionRepository;

    private UserProfileService userProfileService;

    @BeforeEach
    void setUp() {
        userProfileService = new UserProfileService(usuarioRepository, perfilFinancieroRepository,
                configuracionUsuarioRepository, suscripcionRepository);
    }

    private Usuario usuario(long id) {
        return Usuario.builder()
                .idUsuario(id)
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .passwordHash("hash")
                .rol("estudiante")
                .fechaRegistro(LocalDate.of(2026, 1, 1))
                .build();
    }

    @Test
    void getProfileRetornaDatosCompletos() {
        Usuario usuario = usuario(1L);
        PerfilFinanciero perfil = PerfilFinanciero.builder()
                .idPerfil(10L)
                .usuario(usuario)
                .nivelConocimiento("intermedio")
                .nivelIngresos("medio")
                .objetivo("ahorrar")
                .build();
        ConfiguracionUsuario configuracion = ConfiguracionUsuario.builder()
                .idConfig(20L)
                .usuario(usuario)
                .horaEstudio(OffsetTime.parse("07:30:00-05:00"))
                .notifLogros(true)
                .notifRecordatorios(true)
                .notifMarketing(false)
                .build();
        Suscripcion suscripcion = Suscripcion.builder()
                .idSuscripcion(30L)
                .usuario(usuario)
                .plan("Premium")
                .estado("Activa")
                .fechaInicio(LocalDate.of(2026, 1, 1))
                .build();

        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuario));
        when(perfilFinancieroRepository.findByUsuario_IdUsuario(1L)).thenReturn(Optional.of(perfil));
        when(configuracionUsuarioRepository.findByUsuario_IdUsuario(1L)).thenReturn(Optional.of(configuracion));
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(1L, "Activa"))
                .thenReturn(Optional.of(suscripcion));

        UserProfileResponseDTO dto = userProfileService.getProfile(1L);

        assertEquals(1L, dto.getIdUsuario());
        assertEquals("ana@test.com", dto.getCorreo());
        assertEquals("Premium", dto.getPlan());
        assertEquals("Activa", dto.getEstadoSuscripcion());
        assertEquals("intermedio", dto.getPerfilFinanciero().getNivelConocimiento());
        assertEquals("medio", dto.getPerfilFinanciero().getNivelIngresos());
        assertTrue(dto.getConfiguracion().getNotifLogros());
        assertFalse(dto.getConfiguracion().getNotifMarketing());
    }

    @Test
    void getProfileUsuarioInexistenteLanzaNoEncontrado() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class, () -> userProfileService.getProfile(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    void upsertPerfilFinancieroCreaPerfilCuandoNoExiste() {
        Usuario usuario = usuario(2L);
        PerfilFinanciero persistido = PerfilFinanciero.builder()
                .idPerfil(55L)
                .usuario(usuario)
                .nivelConocimiento("avanzado")
                .nivelIngresos("alto")
                .objetivo("invertir")
                .build();

        when(usuarioRepository.findById(2L)).thenReturn(Optional.of(usuario));
        when(perfilFinancieroRepository.findByUsuario_IdUsuario(2L))
                .thenReturn(Optional.empty(), Optional.of(persistido));
        when(perfilFinancieroRepository.save(any(PerfilFinanciero.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(configuracionUsuarioRepository.findByUsuario_IdUsuario(2L)).thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(2L, "Activa"))
                .thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(2L))
                .thenReturn(Optional.empty());

        PerfilFinancieroRequestDTO request = PerfilFinancieroRequestDTO.builder()
                .nivelConocimiento("avanzado")
                .nivelIngresos("alto")
                .objetivo("invertir")
                .build();

        UserProfileResponseDTO dto = userProfileService.upsertPerfilFinanciero(2L, request);

        verify(perfilFinancieroRepository).save(argThat(perfil ->
                "avanzado".equals(perfil.getNivelConocimiento())
                        && "alto".equals(perfil.getNivelIngresos())
                        && "invertir".equals(perfil.getObjetivo())));
        assertEquals("avanzado", dto.getPerfilFinanciero().getNivelConocimiento());
        assertEquals("Free", dto.getPlan());
    }

    @Test
    void upsertPerfilFinancieroActualizaPerfilExistente() {
        Usuario usuario = usuario(3L);
        PerfilFinanciero existente = PerfilFinanciero.builder()
                .idPerfil(60L)
                .usuario(usuario)
                .nivelConocimiento("basico")
                .nivelIngresos("bajo")
                .objetivo("viejo")
                .build();

        when(usuarioRepository.findById(3L)).thenReturn(Optional.of(usuario));
        when(perfilFinancieroRepository.findByUsuario_IdUsuario(3L)).thenReturn(Optional.of(existente));
        when(perfilFinancieroRepository.save(existente)).thenReturn(existente);
        when(configuracionUsuarioRepository.findByUsuario_IdUsuario(3L)).thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(3L, "Activa"))
                .thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(3L))
                .thenReturn(Optional.empty());

        PerfilFinancieroRequestDTO request = PerfilFinancieroRequestDTO.builder()
                .nivelConocimiento("avanzado")
                .nivelIngresos("alto")
                .objetivo("invertir")
                .build();

        userProfileService.upsertPerfilFinanciero(3L, request);

        verify(perfilFinancieroRepository).save(existente);
        assertEquals("avanzado", existente.getNivelConocimiento());
        assertEquals("alto", existente.getNivelIngresos());
        assertEquals("invertir", existente.getObjetivo());
    }

    @Test
    void updateConfiguracionSoloModificaCamposEnviados() {
        Usuario usuario = usuario(4L);
        OffsetTime horaOriginal = OffsetTime.parse("08:00:00-05:00");
        ConfiguracionUsuario configuracion = ConfiguracionUsuario.builder()
                .idConfig(70L)
                .usuario(usuario)
                .horaEstudio(horaOriginal)
                .notifLogros(true)
                .notifRecordatorios(true)
                .notifMarketing(false)
                .build();

        when(usuarioRepository.findById(4L)).thenReturn(Optional.of(usuario));
        when(configuracionUsuarioRepository.findByUsuario_IdUsuario(4L)).thenReturn(Optional.of(configuracion));
        when(configuracionUsuarioRepository.save(configuracion)).thenReturn(configuracion);
        when(perfilFinancieroRepository.findByUsuario_IdUsuario(4L)).thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(4L, "Activa"))
                .thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(4L))
                .thenReturn(Optional.empty());

        ConfiguracionUsuarioRequestDTO request = ConfiguracionUsuarioRequestDTO.builder()
                .notifMarketing(true)
                .build();

        userProfileService.updateConfiguracion(4L, request);

        verify(configuracionUsuarioRepository).save(configuracion);
        assertTrue(configuracion.getNotifMarketing());
        assertTrue(configuracion.getNotifLogros());
        assertTrue(configuracion.getNotifRecordatorios());
        assertEquals(horaOriginal, configuracion.getHoraEstudio());
    }

    @Test
    void listUsersMapeaPaginaDeUsuarios() {
        Usuario usuario = usuario(5L);
        Page<Usuario> page = new PageImpl<>(List.of(usuario), PageRequest.of(0, 10), 1);

        when(usuarioRepository.findAll(any(Pageable.class))).thenReturn(page);
        when(perfilFinancieroRepository.findByUsuario_IdUsuario(5L)).thenReturn(Optional.empty());
        when(configuracionUsuarioRepository.findByUsuario_IdUsuario(5L)).thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(5L, "Activa"))
                .thenReturn(Optional.empty());
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(5L))
                .thenReturn(Optional.empty());

        PageResponseDTO<UserProfileResponseDTO> result = userProfileService.listUsers(PageRequest.of(0, 10));

        assertEquals(1, result.getContent().size());
        assertEquals(5L, result.getContent().get(0).getIdUsuario());
        assertEquals(1L, result.getTotalElements());
        assertEquals(0, result.getPage());
        assertTrue(result.isLast());
        assertNull(result.getContent().get(0).getPerfilFinanciero());
    }
}
