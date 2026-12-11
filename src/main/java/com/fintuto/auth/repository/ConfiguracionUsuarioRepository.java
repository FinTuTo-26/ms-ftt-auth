package com.fintuto.auth.repository;

import com.fintuto.auth.entity.ConfiguracionUsuario;
import org.springframework.data.jpa.repository.JpaRepository;


import java.util.Optional;


public interface ConfiguracionUsuarioRepository extends JpaRepository<ConfiguracionUsuario, Long> {

    Optional<ConfiguracionUsuario> findByUsuario_IdUsuario(long idUsuario);
}
