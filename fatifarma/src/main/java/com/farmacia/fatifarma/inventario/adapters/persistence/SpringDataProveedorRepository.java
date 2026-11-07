package com.farmacia.fatifarma.inventario.adapters.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SpringDataProveedorRepository extends JpaRepository<ProveedorEntity, Long> {
}
