package com.farmacia.fatifarma.venta.ports.out;

import com.farmacia.fatifarma.venta.domain.model.Venta;

import java.util.List;

public interface VentasOutputPort {
    Venta guardar(Venta venta);
    Venta buscarPorId(Long id);
    List<Venta> obtenerTodas();
    /** Ventas registradas por un usuario concreto: base del filtrado por propietario. */
    List<Venta> obtenerPorUsuario(Long usuarioId);
    /** Adjunta la copia de la receta (base64) a la receta de una venta. */
    Venta adjuntarCopiaReceta(Long ventaId, String base64);
}