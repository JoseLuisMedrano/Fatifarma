package com.farmacia.fatifarma.venta.ports.in;

import com.farmacia.fatifarma.venta.domain.model.Venta;
import java.util.List;

public interface VentasInputPort {
    Venta registrarVenta(Venta venta);
    Venta buscarVentaPorId(Long id);
    List<Venta> listarHistorialVentas();
}
