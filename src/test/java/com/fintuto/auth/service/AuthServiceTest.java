package com.fintuto.auth.service;

import com.fintuto.auth.dtos.authDTO.AuthResponseDTO;
import com.fintuto.auth.dtos.authDTO.LoginRequestDTO;
import com.fintuto.auth.dtos.authDTO.RecoverPasswordRequestDTO;
import com.fintuto.auth.dtos.authDTO.RegisterRequestDTO;
import com.fintuto.auth.entity.ConfiguracionUsuario;
import com.fintuto.auth.entity.LogConexion;
import com.fintuto.auth.entity.Suscripcion;
import com.fintuto.auth.entity.Usuario;
import com.fintuto.auth.exception.ApiException;
import com.fintuto.auth.repository.ConfiguracionUsuarioRepository;
import com.fintuto.auth.repository.LogConexionRepository;
import com.fintuto.auth.repository.SuscripcionRepository;
import com.fintuto.auth.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private SuscripcionRepository suscripcionRepository;

    @Mock
    private ConfiguracionUsuarioRepository configuracionUsuarioRepository;

    @Mock
    private LogConexionRepository logConexionRepository;

    @Mock
    private JwtService jwtService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioRepository, suscripcionRepository,
                configuracionUsuarioRepository, logConexionRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerExitoso() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .password("password123")
                .build();

        when(usuarioRepository.existsByCorreo("ana@test.com")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setIdUsuario(1L);
            return usuario;
        });
        when(jwtService.generateToken(anyString(), anyLong(), anyString(), anyString())).thenReturn("token-jwt");

        AuthResponseDTO response = authService.register(request);

        assertNotNull(response);
        assertEquals("token-jwt", response.getToken());
        assertEquals(1L, response.getIdUsuario());
        assertEquals("ana@test.com", response.getCorreo());
        assertEquals("estudiante", response.getRol());
        assertEquals("Free", response.getPlan());

        verify(suscripcionRepository).save(any(Suscripcion.class));
        verify(configuracionUsuarioRepository).save(any(ConfiguracionUsuario.class));
        verify(logConexionRepository).save(argThat(log -> "registro".equals(log.getTipoAccion())));
    }

    @Test
    void registerCorreoDuplicadoLanzaConflicto() {
        RegisterRequestDTO request = RegisterRequestDTO.builder()
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .password("password123")
                .build();

        when(usuarioRepository.existsByCorreo("ana@test.com")).thenReturn(true);

        ApiException exception = assertThrows(ApiException.class, () -> authService.register(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    void loginExitoso() {
        Usuario usuario = Usuario.builder()
                .idUsuario(5L)
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .passwordHash(passwordEncoder.encode("secret123"))
                .rol("estudiante")
                .fechaRegistro(LocalDate.now())
                .build();

        Suscripcion suscripcion = Suscripcion.builder()
                .usuario(usuario)
                .plan("Premium")
                .estado("Activa")
                .fechaInicio(LocalDate.now())
                .build();

        when(usuarioRepository.findByCorreo("ana@test.com")).thenReturn(Optional.of(usuario));
        when(suscripcionRepository.findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(5L, "Activa"))
                .thenReturn(Optional.of(suscripcion));
        when(jwtService.generateToken(anyString(), anyLong(), anyString(), anyString())).thenReturn("token-login");

        LoginRequestDTO request = LoginRequestDTO.builder()
                .correo("ana@test.com")
                .password("secret123")
                .build();

        AuthResponseDTO response = authService.login(request);

        assertNotNull(response);
        assertEquals("token-login", response.getToken());
        assertEquals("Premium", response.getPlan());
        verify(logConexionRepository).save(argThat(log -> "login".equals(log.getTipoAccion())));
    }

    @Test
    void loginPasswordIncorrectoLanzaNoAutorizado() {
        Usuario usuario = Usuario.builder()
                .idUsuario(5L)
                .nombre("Ana Torres")
                .correo("ana@test.com")
                .passwordHash(passwordEncoder.encode("secret123"))
                .rol("estudiante")
                .fechaRegistro(LocalDate.now())
                .build();

        when(usuarioRepository.findByCorreo("ana@test.com")).thenReturn(Optional.of(usuario));

        LoginRequestDTO request = LoginRequestDTO.builder()
                .correo("ana@test.com")
                .password("incorrecta")
                .build();

        ApiException exception = assertThrows(ApiException.class, () -> authService.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        verify(logConexionRepository, never()).save(any(LogConexion.class));
    }

    @Test
    void loginUsuarioNoExisteLanzaNoAutorizado() {
        when(usuarioRepository.findByCorreo("nadie@test.com")).thenReturn(Optional.empty());

        LoginRequestDTO request = LoginRequestDTO.builder()
                .correo("nadie@test.com")
                .password("secret123")
                .build();

        ApiException exception = assertThrows(ApiException.class, () -> authService.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        verify(logConexionRepository, never()).save(any(LogConexion.class));
    }

    @Test
    void logoutRegistraLogConexion() {
        Usuario usuario = Usuario.builder()
                .idUsuario(9L)
                .nombre("Luis")
                .correo("luis@test.com")
                .passwordHash("hash")
                .rol("estudiante")
                .fechaRegistro(LocalDate.now())
                .build();
        when(usuarioRepository.findById(9L)).thenReturn(Optional.of(usuario));

        authService.logout(9L);

        verify(logConexionRepository).save(argThat(log -> "logout".equals(log.getTipoAccion())));
    }

    @Test
    void logoutUsuarioNoExisteLanzaNoEncontrado() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        ApiException exception = assertThrows(ApiException.class, () -> authService.logout(99L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    void recoverPasswordActualizaHashYRegistraLog() {
        Usuario usuario = Usuario.builder()
                .idUsuario(4L)
                .nombre("Ana")
                .correo("ana@test.com")
                .passwordHash(passwordEncoder.encode("vieja123"))
                .rol("estudiante")
                .fechaRegistro(LocalDate.now())
                .build();
        when(usuarioRepository.findByCorreo("ana@test.com")).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RecoverPasswordRequestDTO request = RecoverPasswordRequestDTO.builder()
                .correo("ana@test.com")
                .nuevaPassword("nueva12345")
                .build();

        authService.recoverPassword(request);

        assertTrue(passwordEncoder.matches("nueva12345", usuario.getPasswordHash()));
        verify(usuarioRepository).save(usuario);
        verify(logConexionRepository).save(argThat(log -> "recuperar_password".equals(log.getTipoAccion())));
    }

    @Test
    void recoverPasswordUsuarioNoExisteLanzaNoEncontrado() {
        when(usuarioRepository.findByCorreo("nadie@test.com")).thenReturn(Optional.empty());

        RecoverPasswordRequestDTO request = RecoverPasswordRequestDTO.builder()
                .correo("nadie@test.com")
                .nuevaPassword("nueva12345")
                .build();

        ApiException exception = assertThrows(ApiException.class, () -> authService.recoverPassword(request));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }
}
