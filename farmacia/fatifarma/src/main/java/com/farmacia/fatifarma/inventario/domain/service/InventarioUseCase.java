package com.farmacia.fatifarma.inventario.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.in.InventarioInputPort;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;

import java.util.List;

public class InventarioUseCase implements InventarioInputPort {
    private final InventarioOutputPort inventarioOutputPort;

    public InventarioUseCase(InventarioOutputPort inventarioOutputPort) {
        this.inventarioOutputPort = inventarioOutputPort;
    }

    @Override
    public Proveedor registrarProveedor(Proveedor proveedor) { // ◄ NUEVA IMPLEMENTACIÓN
        if (proveedor == null) {
            throw new IllegalArgumentException("Completa todos los campos del proveedor.");
        }
        proveedor.setRuc(exigirTexto(proveedor.getRuc(), "El RUC"));
        proveedor.setRazonsocial(exigirTexto(proveedor.getRazonsocial(), "La razón social"));
        proveedor.setTelefono(exigirTexto(proveedor.getTelefono(), "El teléfono"));
        proveedor.setEmail(exigirTexto(proveedor.getEmail(), "El correo"));
        if (!proveedor.getRuc().matches("[0-9]{11}")) {
            throw new IllegalArgumentException("Error: El RUC comercial del proveedor debe tener exactamente 11 dígitos.");
        }
        if (!proveedor.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Ingresa un correo válido para el proveedor.");
        }
        return inventarioOutputPort.guardarProveedor(proveedor);
    }

    @Override
    public Producto registrarProducto(Producto producto) {
        validarProducto(producto);
        return inventarioOutputPort.guardarProducto(producto);
    }

    @Override
    public Producto actualizarProducto(Producto producto) {
        if (producto == null || producto.getId() == null || inventarioOutputPort.buscarProductoPorId(producto.getId()).isEmpty()) {
            throw new IllegalArgumentException("No se encontró el medicamento que intentas modificar.");
        }
        validarProducto(producto);
        return inventarioOutputPort.guardarProducto(producto);
    }

    @Override
    public Lote ingresarLote(Lote lote) {
        validarLote(lote);
        return inventarioOutputPort.guardarLote(lote);
    }

    @Override
    public Lote actualizarLote(Lote lote) {
        if (lote == null || lote.getId() == null || inventarioOutputPort.buscarLotePorId(lote.getId()).isEmpty()) {
            throw new IllegalArgumentException("No se encontró el lote que intentas modificar.");
        }
        validarLote(lote);
        return inventarioOutputPort.guardarLote(lote);
    }

    @Override
    public List<Producto> consultarCatalogo() {
        return inventarioOutputPort.obtenerTodosLosProductos();
    }

    @Override
    public List<Lote> listarLotesPorSucursal(Long sucursalId) {
        if (sucursalId == null) {
            throw new IllegalArgumentException("El ID de la sucursal de búsqueda no puede ser nulo.");
        }
        return inventarioOutputPort.obtenerLotesPorSucursal(sucursalId);
    }

    @Override
    public List<Categoria> listarCategorias() {
        return inventarioOutputPort.obtenerTodasLasCategorias();
    }

    @Override
    public Categoria registrarCategoria(Categoria categoria) {
        if (categoria == null) {
            throw new IllegalArgumentException("El nombre de la categoría es obligatorio.");
        }
        categoria.setNombreCategoria(exigirTexto(categoria.getNombreCategoria(), "El nombre de la categoría"));
        return inventarioOutputPort.guardarCategoria(categoria);
    }

    private void validarProducto(Producto producto) {
        if (producto == null || producto.getCategoria() == null || producto.getCategoria().getId() == null) {
            throw new IllegalArgumentException("Selecciona una categoría para el medicamento.");
        }
        producto.setNombre(exigirTexto(producto.getNombre(), "El nombre del medicamento"));
        producto.setFormaFarmaceutica(exigirTexto(producto.getFormaFarmaceutica(), "La forma farmacéutica"));
        producto.setPresentacion(exigirTexto(producto.getPresentacion(), "La presentación"));
        producto.setUnidadInventario(exigirTexto(producto.getUnidadInventario(), "La unidad de inventario"));
        producto.setUnidadStock(exigirTexto(producto.getUnidadStock(), "La unidad de stock"));
        producto.setRegistroSanitario(exigirTexto(producto.getRegistroSanitario(), "El registro sanitario"));
        producto.setCodigoMedicamento(exigirTexto(producto.getCodigoMedicamento(), "El código del medicamento"));
        if (producto.getStockMinimo() == null || producto.getStockMinimo() < 0) {
            throw new IllegalArgumentException("El stock mínimo debe ser cero o mayor.");
        }
        if (producto.getFiscalizadoDigemid() == null) {
            throw new IllegalArgumentException("Indica si el medicamento está fiscalizado por DIGEMID.");
        }
    }

    private void validarLote(Lote lote) {
        if (lote == null || lote.getProducto() == null || lote.getProducto().getId() == null
                || lote.getSucursal() == null || lote.getSucursal().getId() == null
                || lote.getProveedor() == null || lote.getProveedor().getId() == null) {
            throw new IllegalArgumentException("Selecciona el medicamento, la sucursal y el proveedor del lote.");
        }
        lote.setCodigoLote(exigirTexto(lote.getCodigoLote(), "El código del lote"));
        lote.setUsuarioRegistro(exigirTexto(lote.getUsuarioRegistro(), "El usuario que registra el lote"));
        if (lote.getCantidad() == null || lote.getCantidad() <= 0) {
            throw new IllegalArgumentException("La cantidad del lote debe ser mayor a cero.");
        }
        if (lote.getPrecioVenta() == null || !Double.isFinite(lote.getPrecioVenta()) || lote.getPrecioVenta() < 0) {
            throw new IllegalArgumentException("El precio de venta debe ser cero o mayor.");
        }
        if (lote.getFechaVencimiento() == null) {
            throw new IllegalArgumentException("La fecha de vencimiento es obligatoria.");
        }
    }

    private String exigirTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " es obligatorio.");
        }
        return valor.trim();
    }

    @Override
    public List<Sucursal> listarSucursales() {
        return inventarioOutputPort.obtenerTodasLasSucursales();
    }

    @Override
    public List<Proveedor> listarProveedores() {
        return inventarioOutputPort.obtenerTodosLosProveedores();
    }
}
