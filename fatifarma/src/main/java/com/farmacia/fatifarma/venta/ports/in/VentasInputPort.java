package com.farmacia.fatifarma.venta.ports.in;

import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.venta.domain.model.EtapaVenta;
import com.farmacia.fatifarma.venta.domain.model.Venta;

import java.util.List;
import java.util.function.Consumer;

public interface VentasInputPort {
    /**
     * El actor es la identidad de la sesion validada. El usuario que se atribuye la venta
     * se toma de ahi, nunca del cuerpo de la peticion.
     */
    Venta registrarVenta(Venta venta, Actor actor);
    default Venta registrarVenta(Venta venta, Actor actor, Consumer<EtapaVenta> registrarEtapa) {
        return registrarVenta(venta, actor);
    }
    /**
     * Devuelve null si la venta no existe o si el actor no es su propietario: en ambos
     * casos la respuesta es la misma para no confirmar la existencia de ventas ajenas.
     */
    Venta buscarVentaPorId(Long id, Actor actor);
    /** El propietario ve todo el historico; el resto, solo las ventas que registro. */
    List<Venta> listarHistorialVentas(Actor actor);
    /**
     * Adjunta la copia de la receta (base64) a una venta con receta.
     * Solo el propietario o quien registro la venta pueden hacerlo; el resto
     * de los datos de la venta y la receta quedan intactos.
     */
    Venta adjuntarCopiaReceta(Long ventaId, String base64, Actor actor);
}