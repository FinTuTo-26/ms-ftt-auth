package com.fintuto.auth.dtos.userDTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponseDTO {

    private long idUsuario;
    private String nombre;
    private String correo;
    private String rol;
    private LocalDate fechaRegistro;
    private String plan;
    private String estadoSuscripcion;
    private PerfilFinancieroRequestDTO perfilFinanciero;
    private ConfiguracionUsuarioRequestDTO configuracion;
}
