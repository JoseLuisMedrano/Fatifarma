package com.farmacia.fatifarma.inventario.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SpringDataLoteRepository extends JpaRepository<LoteEntity, Long> {
    List<LoteEntity> findBySucursalId(Long sucursalId);
}
