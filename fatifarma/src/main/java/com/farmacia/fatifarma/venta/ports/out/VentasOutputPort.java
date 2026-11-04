package com.farmacia.fatifarma.venta.ports.out;

import com.farmacia.fatifarma.venta.domain.model.Venta;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface VentasOutputPort {
    Venta guardar(Venta venta);
    Venta buscarPorId(Long id);
    List<Venta> obtenerTodas();
    /** Ventas registradas por un usuario concreto: base del filtrado por propietario. */
    List<Venta> obtenerPorUsuario(Long usuarioId);
    Optional<BigDecimal> precioPorPresentacion(Long loteId, String presentacion);
    /** Adjunta la copia de la receta (base64) a la receta de una venta. */
    Venta adjuntarCopiaReceta(Long ventaId, String base64);
}