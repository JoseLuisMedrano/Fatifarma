package com.farmacia.fatifarma.venta.ports.out;

import com.farmacia.fatifarma.venta.domain.model.Venta;

import java.util.List;

public interface VentasOutputPort {
    Venta guardar(Venta venta);
    Venta buscarPorId(Long id);
    List<Venta> obtenerTodas();
}
