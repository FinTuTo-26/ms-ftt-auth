package com.fintuto.auth.repository;

import com.fintuto.auth.entity.Suscripcion;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;


public interface SuscripcionRepository extends JpaRepository<Suscripcion, Long> {

    Optional<Suscripcion> findFirstByUsuario_IdUsuarioAndEstadoOrderByFechaInicioDesc(long idUsuario, String estado);

    Optional<Suscripcion> findFirstByUsuario_IdUsuarioOrderByFechaInicioDesc(long idUsuario);
}
