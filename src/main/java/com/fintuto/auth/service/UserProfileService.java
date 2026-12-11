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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserProfileService {

    private static final String ESTADO_ACTIVA = "Activa";

    private final UsuarioRepository usuarioRepository;
    private final PerfilFinancieroRepository perfilFinancieroRepository;
    private final ConfiguracionUsuarioRepository configuracionUsuarioRepository;
    private final SuscripcionRepository suscripcionRepository;

    public UserProfileService(UsuarioRepository usuarioRepository,
                              PerfilFinancieroRepository perfilFinancieroRepository,
                              ConfiguracionUsuarioRepository configuracionUsuarioRepository,
                              SuscripcionRepository suscripcionRepository) {
        this.usuarioRepository = usuarioRepository;
        this.perfilFinancieroRepository = perfilFinancieroRepository;
        this.configuracionUsuarioRepository = configuracionUsuarioRepository;
        this.suscripcionRepository = suscripcionRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponseDTO getProfile(long idUsuario) {
        Usuario usuario = obtenerUsuario(idUsuario);
        PerfilFinanciero perfil = perfilFinancieroRepository.findByUsuario_IdUsuario(idUsuario).orElse(null);
        ConfiguracionUsuario configuracion = configuracionUsuarioRepository.findByUsuario_IdUsuario(idUsuario).orElse(null);
        Suscripcion suscripcion = obtenerSuscripcion(idUsuario);
        return mapToDTO(usuario, perfil, configuracion, suscripcion);
    }

    @Transactional
    public UserProfileResponseDTO upsertPerfilFinanciero(long idUsuario, PerfilFinancieroRequestDTO request) {
        Usuario usuario = obtenerUsuario(idUsuario);

        PerfilFinanciero perfil = perfilFinancieroRepository.findByUsuario_IdUsuario(idUsuario)
                .orElseGet(() -> PerfilFinanciero.builder().usuario(usuario).build());

        perfil.setNivelConocimiento(request.getNivelConocimiento());
        perfil.setNivelIngresos(request.getNivelIngresos());
        perfil.setObjetivo(request.getObjetivo());
        perfilFinancieroRepository.save(perfil);

        return getProfile(idUsuario);
    }

    @Transactional
    public UserProfileResponseDTO updateConfiguracion(long idUsuario, ConfiguracionUsuarioRequestDTO request) {
        Usuario usuario = obtenerUsuario(idUsuario);

        ConfiguracionUsuario configuracion = configuracionUsuarioRepository.findByUsuario_IdUsuario(idUsuario)
                .orElseGet(() -> ConfiguracionUsuario.builder().usuario(usuario).build());

        if (request.getHoraEstudio() != null) {
            configuracion.setHoraEstudio(request.getHoraEstudio());
        }
        if (request.getNotifLogros() != null) {
            configuracion.setNotifLogros(request.getNotifLogros());
        }
        if (request.getNotifRecordatorios() != null) {
            configuracion.setNotifRecordatorios(request.getNotifRecordatorios());
        }
        if (request.getNotifMarketing() != null) {
            configuracion.setNotifMarketing(request.getNotifMarketing());
        }
        configuracionUsuarioRepository.save(configuracion);

        return getProfile(idUsuario);
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<UserProfileResponseDTO> listUsers(Pageable pageable) {
        Page<Usuario> page = usuarioRepository.findAll(pageable);

        List<UserProfileResponseDTO> content = page.getContent().stream()
                .map(usuario -> {
                    PerfilFinanciero perfil = perfilFinancieroRepository
                            .findByUsuario_IdUsuario(usuario.getIdUsuario()).orElse(null);
                    ConfiguracionUsuario configuracion = configuracionUsuarioRepository
                            .findByUsuario_IdUsuario(usuario.getIdUsuario()).orElse(null);
                    Suscripcion suscripcion = obtenerSuscripcion(usuario.getIdUsuario());
                    return mapToDTO(usuario, perfil, configuracion, suscripcion);
                })
                .toList();

        return PageResponseDTO.<UserProfileResponseDTO>builder()
                .content(content)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    private Usuario obtenerUsuario(long idUsuario) {
        return usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> ApiException.notFound("Usuario no encontrado"));
    }

    private Suscripcion obtenerSuscripcion(long idUsuario) {
        return suscripcionRepository
                .findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(idUsuario, ESTADO_ACTIVA)
                .orElseGet(() -> suscripcionRepository
                        .findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(idUsuario)
                        .orElse(null));
    }

    private UserProfileResponseDTO mapToDTO(Usuario usuario,
                                            PerfilFinanciero perfil,
                                            ConfiguracionUsuario configuracion,
                                            Suscripcion suscripcion) {
        PerfilFinancieroRequestDTO perfilDTO = perfil == null ? null : PerfilFinancieroRequestDTO.builder()
                .nivelConocimiento(perfil.getNivelConocimiento())
                .nivelIngresos(perfil.getNivelIngresos())
                .objetivo(perfil.getObjetivo())
                .build();

        ConfiguracionUsuarioRequestDTO configuracionDTO = configuracion == null ? null
                : ConfiguracionUsuarioRequestDTO.builder()
                        .horaEstudio(configuracion.getHoraEstudio())
                        .notifLogros(configuracion.getNotifLogros())
                        .notifRecordatorios(configuracion.getNotifRecordatorios())
                        .notifMarketing(configuracion.getNotifMarketing())
                        .build();

        return UserProfileResponseDTO.builder()
                .idUsuario(usuario.getIdUsuario())
                .nombre(usuario.getNombre())
                .correo(usuario.getCorreo())
                .rol(usuario.getRol())
                .fechaRegistro(usuario.getFechaRegistro())
                .plan(suscripcion != null ? suscripcion.getPlan() : "Free")
                .estadoSuscripcion(suscripcion != null ? suscripcion.getEstado() : null)
                .perfilFinanciero(perfilDTO)
                .configuracion(configuracionDTO)
                .build();
    }
}
