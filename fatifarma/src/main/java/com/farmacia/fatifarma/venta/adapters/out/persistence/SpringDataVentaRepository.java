package com.farmacia.fatifarma.venta.adapters.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SpringDataVentaRepository extends JpaRepository<VentaEntity,Long> {

    /** Ventas de un usuario: evita traer el historico completo para filtrar en memoria. */
    List<VentaEntity> findByUsuarioId(Long usuarioId);
}
