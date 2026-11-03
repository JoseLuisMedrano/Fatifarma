package com.farmacia.fatifarma.seguridad.adapters.out.persistence;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface SpringDataRolRepository extends JpaRepository<RolEntity, Long> {
    Optional<RolEntity> findByNombreRol(String nombreRol);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select rol from RolEntity rol where rol.nombreRol = :nombreRol")
    Optional<RolEntity> bloquearPorNombre(@Param("nombreRol") String nombreRol);
}
