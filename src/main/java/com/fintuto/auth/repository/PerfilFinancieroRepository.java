package com.fintuto.auth.repository;

import com.fintuto.auth.entity.PerfilFinanciero;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;


public interface PerfilFinancieroRepository extends JpaRepository<PerfilFinanciero, Long> {

    Optional<PerfilFinanciero> findByUsuario_IdUsuario(long idUsuario);
}
