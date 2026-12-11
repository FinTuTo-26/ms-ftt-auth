package com.fintuto.auth.dtos.authDTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponseDTO {

    private String token;
    private String tokenType;
    private long idUsuario;
    private String nombre;
    private String correo;
    private String rol;
    private String plan;
}
