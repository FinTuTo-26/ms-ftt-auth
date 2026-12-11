package com.fintuto.auth.controller;

import com.fintuto.auth.dtos.HttpGlobalResponseDTO;
import com.fintuto.auth.dtos.authDTO.AuthResponseDTO;
import com.fintuto.auth.dtos.authDTO.LoginRequestDTO;
import com.fintuto.auth.dtos.authDTO.RecoverPasswordRequestDTO;
import com.fintuto.auth.dtos.authDTO.RegisterRequestDTO;
import com.fintuto.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<HttpGlobalResponseDTO<AuthResponseDTO>> register(
            @Valid @RequestBody RegisterRequestDTO request) {
        AuthResponseDTO response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(HttpGlobalResponseDTO.ok("Usuario registrado correctamente", response));
    }

    @PostMapping("/login")
    public ResponseEntity<HttpGlobalResponseDTO<AuthResponseDTO>> login(
            @Valid @RequestBody LoginRequestDTO request) {
        AuthResponseDTO response = authService.login(request);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Inicio de sesión exitoso", response));
    }

    @PostMapping("/logout")
    public ResponseEntity<HttpGlobalResponseDTO<Void>> logout(
            @RequestAttribute("idUsuario") long idUsuario) {
        authService.logout(idUsuario);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Sesión cerrada correctamente", null));
    }

    @PostMapping("/recover-password")
    public ResponseEntity<HttpGlobalResponseDTO<Void>> recoverPassword(
            @Valid @RequestBody RecoverPasswordRequestDTO request) {
        authService.recoverPassword(request);
        return ResponseEntity.ok(HttpGlobalResponseDTO.ok("Contraseña actualizada correctamente", null));
    }
}
