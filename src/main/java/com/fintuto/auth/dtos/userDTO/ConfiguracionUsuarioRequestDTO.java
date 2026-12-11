package com.fintuto.auth.dtos.userDTO;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionUsuarioRequestDTO {

    private OffsetTime horaEstudio;
    private Boolean notifLogros;
    private Boolean notifRecordatorios;
    private Boolean notifMarketing;
}
