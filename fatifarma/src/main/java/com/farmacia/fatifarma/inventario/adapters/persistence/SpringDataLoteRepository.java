package com.farmacia.fatifarma.inventario.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpringDataLoteRepository extends JpaRepository<LoteEntity, Long> {
    List<LoteEntity> findBySucursalId(Long sucursalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select lote from LoteEntity lote where lote.id = :id")
    Optional<LoteEntity> findByIdForUpdate(@Param("id") Long id);
}
