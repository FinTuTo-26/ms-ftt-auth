package com.fintuto.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetTime;

@Entity
@Table(name = "configuracion_usuario")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConfiguracionUsuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_config")
    private long idConfig;

    @OneToOne
    @JoinColumn(name = "id_usuario", nullable = false)
    private Usuario usuario;

    @Column(name = "hora_estudio")
    private OffsetTime horaEstudio;

    @Builder.Default
    @Column(name = "notif_logros", nullable = false)
    private Boolean notifLogros = Boolean.TRUE;

    @Builder.Default
    @Column(name = "notif_recordatorios", nullable = false)
    private Boolean notifRecordatorios = Boolean.TRUE;

    @Builder.Default
    @Column(name = "notif_marketing", nullable = false)
    private Boolean notifMarketing = Boolean.FALSE;
}
