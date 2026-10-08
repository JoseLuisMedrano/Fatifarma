package com.farmacia.fatifarma.inventario.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SpringDataMedicamentoRepository extends JpaRepository<MedicamentoEntity, Long> {

    Optional<MedicamentoEntity> findByProductoId(Long productoId);

    long countByProductoId(Long productoId);
}