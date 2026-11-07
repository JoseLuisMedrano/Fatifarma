package com.farmacia.fatifarma.seguridad.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataCodigoRecuperacion extends JpaRepository<CodigoRecuperacionEntity, Long> {
    Optional<CodigoRecuperacionEntity> findByUsuarioAndCodigoAndUtilizadoFalse(UsuarioEntity usuario, String codigo);

    boolean existsByCodigo(String codigo);
}
