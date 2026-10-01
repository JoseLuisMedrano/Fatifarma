package com.farmacia.fatifarma.inventario.ports.in;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;

import java.util.List;

public interface InventarioInputPort {
    Producto registrarProducto(Producto producto);
    Producto actualizarProducto(Producto producto);
    Lote ingresarLote(Lote lote);
    Lote actualizarLote(Lote lote);
    Proveedor registrarProveedor(Proveedor proveedor);
    List<Producto> consultarCatalogo();
    List<Lote> listarLotesPorSucursal(Long sucursalId);
    List<Categoria> listarCategorias();
    Categoria registrarCategoria(Categoria categoria);
    List<Sucursal> listarSucursales();
    List<Proveedor> listarProveedores();
}
