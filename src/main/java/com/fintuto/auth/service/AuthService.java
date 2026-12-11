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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final SuscripcionRepository suscripcionRepository;
    private final ConfiguracionUsuarioRepository configuracionUsuarioRepository;
    private final LogConexionRepository logConexionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository,
                       SuscripcionRepository suscripcionRepository,
                       ConfiguracionUsuarioRepository configuracionUsuarioRepository,
                       LogConexionRepository logConexionRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.suscripcionRepository = suscripcionRepository;
        this.configuracionUsuarioRepository = configuracionUsuarioRepository;
        this.logConexionRepository = logConexionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponseDTO register(RegisterRequestDTO request) {
        if (usuarioRepository.existsByCorreo(request.getCorreo())) {
            throw ApiException.conflict("El correo ya se encuentra registrado");
        }

        LocalDate hoy = LocalDate.now();
        Usuario usuario = Usuario.builder()
                .nombre(request.getNombre())
                .correo(request.getCorreo())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .rol("estudiante")
                .fechaRegistro(hoy)
                .build();
        usuario = usuarioRepository.save(usuario);

        Suscripcion suscripcion = Suscripcion.builder()
                .usuario(usuario)
                .plan("Free")
                .estado("Activa")
                .fechaInicio(hoy)
                .fechaFin(hoy.plusMonths(1))
                .build();
        suscripcionRepository.save(suscripcion);

        ConfiguracionUsuario configuracion = ConfiguracionUsuario.builder()
                .usuario(usuario)
                .notifLogros(Boolean.TRUE)
                .notifRecordatorios(Boolean.TRUE)
                .notifMarketing(Boolean.FALSE)
                .build();
        configuracionUsuarioRepository.save(configuracion);

        registrarLogConexion(usuario, "registro");

        String token = jwtService.generateToken(usuario.getCorreo(), usuario.getIdUsuario(), usuario.getRol(),
                suscripcion.getPlan());

        return AuthResponseDTO.builder()
                .token(token)
                .tokenType("Bearer")
                .idUsuario(usuario.getIdUsuario())
                .nombre(usuario.getNombre())
                .correo(usuario.getCorreo())
                .rol(usuario.getRol())
                .plan(suscripcion.getPlan())
                .build();
    }

    @Transactional
    public AuthResponseDTO login(LoginRequestDTO request) {
        Usuario usuario = usuarioRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> ApiException.unauthorized("Credenciales inválidas"));

        if (!passwordEncoder.matches(request.getPassword(), usuario.getPasswordHash())) {
            throw ApiException.unauthorized("Credenciales inválidas");
        }

        Suscripcion suscripcion = suscripcionRepository
                .findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(usuario.getIdUsuario(), "Activa")
                .orElseGet(() -> suscripcionRepository
                        .findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(usuario.getIdUsuario())
                        .orElse(null));

        String plan = suscripcion != null ? suscripcion.getPlan() : "Free";

        registrarLogConexion(usuario, "login");

        String token = jwtService.generateToken(usuario.getCorreo(), usuario.getIdUsuario(), usuario.getRol(), plan);

        return AuthResponseDTO.builder()
                .token(token)
                .tokenType("Bearer")
                .idUsuario(usuario.getIdUsuario())
                .nombre(usuario.getNombre())
                .correo(usuario.getCorreo())
                .rol(usuario.getRol())
                .plan(plan)
                .build();
    }

    @Transactional
    public void logout(long idUsuario) {
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
        registrarLogConexion(usuario, "logout");
    }

    @Transactional
    public void recoverPassword(RecoverPasswordRequestDTO request) {
        Usuario usuario = usuarioRepository.findByCorreo(request.getCorreo())
                .orElseThrow(() -> ApiException.notFound("No existe un usuario con el correo indicado"));

        usuario.setPasswordHash(passwordEncoder.encode(request.getNuevaPassword()));
        usuarioRepository.save(usuario);

        registrarLogConexion(usuario, "recuperar_password");
    }

    private void registrarLogConexion(Usuario usuario, String tipoAccion) {
        LogConexion log = LogConexion.builder()
                .usuario(usuario)
                .fechaHora(OffsetDateTime.now())
                .tipoAccion(tipoAccion)
                .build();
        logConexionRepository.save(log);
    }
}
