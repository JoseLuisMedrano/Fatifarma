package com.farmacia.fatifarma.inventario.ports.out;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;

import java.util.List;
import java.util.Optional;

public interface InventarioOutputPort {
    Producto guardarProducto(Producto producto);
    Lote guardarLote(Lote lote);
    Proveedor guardarProveedor(Proveedor proveedor);
    Optional<Proveedor> buscarProveedorPorId(Long id);
    List<Producto> obtenerTodosLosProductos();
    List<Lote> obtenerLotesPorSucursal(Long sucursalId);
    Optional<Producto> buscarProductoPorId(Long id);
    Optional<Lote> buscarLotePorId(Long id);
    List<Categoria> obtenerTodasLasCategorias();
    Categoria guardarCategoria(Categoria categoria);
    List<Sucursal> obtenerTodasLasSucursales();
    Sucursal guardarSucursal(Sucursal sucursal);
    List<Proveedor> obtenerTodosLosProveedores();
}
