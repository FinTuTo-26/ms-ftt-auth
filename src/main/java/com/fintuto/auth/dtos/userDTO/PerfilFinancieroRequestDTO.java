package com.fintuto.auth.dtos.userDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerfilFinancieroRequestDTO {

    @NotBlank(message = "El nivel de conocimiento es obligatorio")
    @Size(max = 20, message = "El nivel de conocimiento no debe superar los 20 caracteres")
    private String nivelConocimiento;

    @NotBlank(message = "El nivel de ingresos es obligatorio")
    @Size(max = 50, message = "El nivel de ingresos no debe superar los 50 caracteres")
    private String nivelIngresos;

    @Size(max = 150, message = "El objetivo no debe superar los 150 caracteres")
    private String objetivo;
}
