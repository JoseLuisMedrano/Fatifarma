package com.farmacia.fatifarma.inventario.adapters.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpringDataProductoRepository extends JpaRepository<ProductoEntity, Long> {

    @Override
    @EntityGraph(attributePaths = "medicamento")
    List<ProductoEntity> findAll();

    @Override
    @EntityGraph(attributePaths = "medicamento")
    Optional<ProductoEntity> findById(Long id);
}