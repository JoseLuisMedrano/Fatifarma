package com.farmacia.fatifarma.venta.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataMedicoRepository extends JpaRepository<MedicoEntity, Long> {

    Optional<MedicoEntity> findByRne(String rne);

    Optional<MedicoEntity> findByNombreAndColegiaturaAndTipoColegiatura(
            String nombre, String colegiatura, String tipoColegiatura);
}