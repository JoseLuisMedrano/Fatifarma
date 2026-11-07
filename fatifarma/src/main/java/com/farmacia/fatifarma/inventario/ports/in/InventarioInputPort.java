package com.farmacia.fatifarma.inventario.ports.in;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;

import java.util.List;

public interface InventarioInputPort {
    Producto registrarProducto(Producto producto);
    Producto actualizarProducto(Producto producto);
    /**
     * El usuario que registra el lote se toma del actor de la sesion: el valor que envie el
     * cliente se descarta para que el lote no pueda quedar atribuido a otra persona.
     */
    Lote ingresarLote(Lote lote, Actor actor);
    /** Solo el propietario puede mover un lote de una sucursal a otra. */
    Lote actualizarLote(Lote lote, Actor actor);
    Proveedor registrarProveedor(Proveedor proveedor);
    List<Producto> consultarCatalogo();
    List<Lote> listarLotesPorSucursal(Long sucursalId, Actor actor);
    List<Categoria> listarCategorias();
    Categoria registrarCategoria(Categoria categoria);
    List<Sucursal> listarSucursales();
    Sucursal registrarSucursal(Sucursal sucursal, Actor actor);
    List<Proveedor> listarProveedores();
}
