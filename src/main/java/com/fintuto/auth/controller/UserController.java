package com.fintuto.auth.controller;

import com.fintuto.auth.dtos.HttpGlobalResponseDTO;
import com.fintuto.auth.dtos.PageResponseDTO;
import com.fintuto.auth.dtos.userDTO.ConfiguracionUsuarioRequestDTO;
import com.fintuto.auth.dtos.userDTO.PerfilFinancieroRequestDTO;
import com.fintuto.auth.dtos.userDTO.UserProfileResponseDTO;
import com.fintuto.auth.security.RequireRole;
import com.fintuto.auth.service.UserProfileService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth/users")
public class UserController {

    private final UserProfileService userProfileService;

    public UserController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping("/me")
    public ResponseEntity<HttpGlobalResponseDTO<UserProfileResponseDTO>> getMyProfile(
            @RequestAttribute("idUsuario") long idUsuario) {
        UserProfileResponseDTO profile = userProfileService.getProfile(idUsuario);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Perfil obtenido correctamente", profile));
    }

    @PutMapping("/perfil-financiero")
    public ResponseEntity<HttpGlobalResponseDTO<UserProfileResponseDTO>> updatePerfilFinanciero(
            @RequestAttribute("idUsuario") long idUsuario,
            @Valid @RequestBody PerfilFinancieroRequestDTO request) {
        UserProfileResponseDTO profile = userProfileService.upsertPerfilFinanciero(idUsuario, request);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Perfil financiero actualizado correctamente", profile));
    }

    @PutMapping("/configuracion")
    public ResponseEntity<HttpGlobalResponseDTO<UserProfileResponseDTO>> updateConfiguracion(
            @RequestAttribute("idUsuario") long idUsuario,
            @RequestBody ConfiguracionUsuarioRequestDTO request) {
        UserProfileResponseDTO profile = userProfileService.updateConfiguracion(idUsuario, request);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Configuración actualizada correctamente", profile));
    }

    @GetMapping
    @RequireRole({"administrador"})
    public ResponseEntity<HttpGlobalResponseDTO<PageResponseDTO<UserProfileResponseDTO>>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        PageResponseDTO<UserProfileResponseDTO> result = userProfileService.listUsers(pageable);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Usuarios obtenidos correctamente", result));
    }
}
