package com.farmacia.fatifarma.venta.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataRecetaRepository extends JpaRepository<RecetaEntity,Long> {
    Optional<RecetaEntity> findByRecetaNumero(String recetaNumero);
}
