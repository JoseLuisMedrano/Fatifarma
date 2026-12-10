package com.farmacia.fatifarma.inventario.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.in.InventarioInputPort;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException;
import com.farmacia.fatifarma.seguridad.domain.model.Actor;
import com.farmacia.fatifarma.shared.validation.DocumentoPeruano;

import java.util.List;
import java.math.BigDecimal;
import java.math.RoundingMode;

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
        proveedor.setRuc(exigirTexto(proveedor.getRuc(), "El RUC", 11));
        proveedor.setRazonsocial(exigirTexto(proveedor.getRazonsocial(), "La razón social", 255));
        proveedor.setTelefono(exigirTexto(proveedor.getTelefono(), "El teléfono", 20));
        proveedor.setEmail(exigirTexto(proveedor.getEmail(), "El correo", 255));
        if (!DocumentoPeruano.esRucValido(proveedor.getRuc())) {
            throw new IllegalArgumentException("Error: ingresa un RUC comercial válido.");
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
    public Lote ingresarLote(Lote lote, Actor actor) {
        exigirActor(actor);
        // La atribucion del lote sale de la sesion, no del cuerpo de la peticion
        lote.setUsuarioRegistro(actor.getEmail());
        validarLote(lote);
        return inventarioOutputPort.guardarLote(lote);
    }

    /**
     * Un lote pertenece a su sucursal. Moverlo de una a otra es una escritura sobre el
     * inventario de otra sede, asi que se reserva al propietario; el resto de campos si los
     * puede modificar quien ya tenga permiso sobre el endpoint.
     */
    @Override
    public Lote actualizarLote(Lote lote, Actor actor) {
        exigirActor(actor);
        if (lote == null || lote.getId() == null) {
            throw new IllegalArgumentException("No se encontró el lote que intentas modificar.");
        }
        Lote persistido = inventarioOutputPort.buscarLotePorId(lote.getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el lote que intentas modificar."));
        if (cambiaDeSucursal(persistido, lote) && !actor.esPropietario()) {
            throw new AccesoDenegadoException("Solo el propietario puede mover un lote de una sucursal a otra.");
        }
        validarLote(lote);
        return inventarioOutputPort.guardarLote(lote);
    }

    private boolean cambiaDeSucursal(Lote persistido, Lote solicitado) {
        Long sucursalPersistida = persistido.getSucursal() != null ? persistido.getSucursal().getId() : null;
        Long sucursalSolicitada = solicitado.getSucursal() != null ? solicitado.getSucursal().getId() : null;
        return sucursalPersistida == null ? sucursalSolicitada != null : !sucursalPersistida.equals(sucursalSolicitada);
    }

    private void exigirActor(Actor actor) {
        if (actor == null || actor.getUsuarioId() == null) {
            throw new AccesoDenegadoException("No hay una sesion autenticada para esta operacion.");
        }
    }

    @Override
    public List<Producto> consultarCatalogo() {
        return inventarioOutputPort.obtenerTodosLosProductos();
    }

    @Override
    public List<Lote> listarLotesPorSucursal(Long sucursalId, Actor actor) {
        exigirActor(actor);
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
        categoria.setNombreCategoria(exigirTexto(categoria.getNombreCategoria(), "El nombre de la categoría", 100));
        return inventarioOutputPort.guardarCategoria(categoria);
    }

    private void validarProducto(Producto producto) {
        if (producto == null || producto.getCategoria() == null || producto.getCategoria().getId() == null) {
            throw new IllegalArgumentException("Selecciona una categoría para el medicamento.");
        }
        producto.setNombre(exigirTexto(producto.getNombre(), "El nombre del medicamento", 255));
        producto.setFormaFarmaceutica(exigirTexto(producto.getFormaFarmaceutica(), "La forma farmacéutica", 100));
        producto.setPresentacion(exigirTexto(producto.getPresentacion(), "La presentación", 150));
        producto.setUnidadInventario(exigirTexto(producto.getUnidadInventario(), "La unidad de inventario", 50));
        producto.setUnidadStock(exigirTexto(producto.getUnidadStock(), "La unidad de stock", 50));
        producto.setRegistroSanitario(exigirTexto(producto.getRegistroSanitario(), "El registro sanitario", 100));
        producto.setCodigoMedicamento(exigirTexto(producto.getCodigoMedicamento(), "El código del medicamento", 100));
        if (producto.getLaboratorio() != null) {
            exigirLongitud(producto.getLaboratorio(), 255, "El laboratorio");
        }
        if (producto.getStockMinimo() == null || producto.getStockMinimo() < 0) {
            throw new IllegalArgumentException("El stock mínimo debe ser cero o mayor.");
        }
        exigirCantidadPositivaONula(producto.getUnidadesPorBlister(), "Las unidades por blíster deben ser mayores a cero.");
        exigirCantidadPositivaONula(producto.getUnidadesPorCaja(), "Las unidades por caja deben ser mayores a cero.");
        if (producto.getFiscalizadoDigemid() == null) {
            throw new IllegalArgumentException("Indica si el medicamento está fiscalizado por DIGEMID.");
        }
    }

    /**
     * Las cantidades por empaque son opcionales, pero si se informan deben ser
     * positivas: un blister negativo describe un empaque inexistente.
     */
    private void exigirCantidadPositivaONula(Integer cantidad, String mensaje) {
        if (cantidad != null && cantidad <= 0) {
            throw new IllegalArgumentException(mensaje);
        }
    }

    private void validarLote(Lote lote) {
        if (lote == null || lote.getProducto() == null || lote.getProducto().getId() == null
                || lote.getSucursal() == null || lote.getSucursal().getId() == null
                || lote.getProveedor() == null || lote.getProveedor().getId() == null) {
            throw new IllegalArgumentException("Selecciona el medicamento, la sucursal y el proveedor del lote.");
        }
        lote.setCodigoLote(exigirTexto(lote.getCodigoLote(), "El código del lote", 100));
        lote.setUsuarioRegistro(exigirTexto(lote.getUsuarioRegistro(), "El usuario que registra el lote", 255));
        if (lote.getUbicacionAnaquel() != null) {
            exigirLongitud(lote.getUbicacionAnaquel(), 255, "La ubicación del anaquel");
        }
        if (lote.getCantidad() == null || lote.getCantidad() <= 0) {
            throw new IllegalArgumentException("La cantidad del lote debe ser mayor a cero.");
        }
        lote.setPrecioVenta(validarPrecio(lote.getPrecioVenta(), "El precio por unidad", true));
        lote.setPrecioBlister(validarPrecio(lote.getPrecioBlister(), "El precio por blíster", false));
        lote.setPrecioCaja(validarPrecio(lote.getPrecioCaja(), "El precio por caja", false));
        Producto producto = inventarioOutputPort.buscarProductoPorId(lote.getProducto().getId())
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el medicamento seleccionado."));
        if (producto.getUnidadesPorBlister() != null && lote.getPrecioBlister() == null) {
            throw new IllegalArgumentException("Configura el precio por blíster para este medicamento.");
        }
        if (producto.getUnidadesPorCaja() != null && lote.getPrecioCaja() == null) {
            throw new IllegalArgumentException("Configura el precio por caja para este medicamento.");
        }
        if (lote.getFechaVencimiento() == null) {
            throw new IllegalArgumentException("La fecha de vencimiento es obligatoria.");
        }
        if (lote.getFechaVencimiento().isBefore(java.time.LocalDate.now())) {
            throw new IllegalArgumentException("No se puede registrar un lote con fecha de vencimiento vencida.");
        }
    }

    private BigDecimal validarPrecio(BigDecimal precio, String campo, boolean obligatorio) {
        if (precio == null) {
            if (obligatorio) {
                throw new IllegalArgumentException(campo + " es obligatorio.");
            }
            return null;
        }
        if (obligatorio && precio.signum() <= 0) {
            throw new IllegalArgumentException(campo + " debe ser mayor a cero.");
        }
        if (!obligatorio && precio.signum() <= 0) {
            throw new IllegalArgumentException(campo + " debe ser mayor a cero.");
        }
        try {
            return precio.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(campo + " admite como máximo dos decimales.");
        }
    }

    /**
     * Exige texto no vacio y dentro del ancho de la columna: sin el limite de longitud, un
     * texto enorme llegaba al INSERT y devolvia un 500 con el mensaje de MySQL.
     */
    private String exigirTexto(String valor, String campo, int maximo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " es obligatorio.");
        }
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }

    private void exigirLongitud(String valor, int maximo, String campo) {
        if (valor != null && valor.length() > maximo) {
            throw new IllegalArgumentException(campo + " no puede superar los " + maximo + " caracteres.");
        }
    }

    @Override
    public List<Sucursal> listarSucursales() {
        return inventarioOutputPort.obtenerTodasLasSucursales();
    }

    @Override
    public Sucursal registrarSucursal(Sucursal sucursal, Actor actor) {
        if (actor == null || !actor.esPropietario()) {
            throw new AccesoDenegadoException("Solo el propietario puede registrar sucursales.");
        }
        if (sucursal == null) {
            throw new IllegalArgumentException("El nombre de la sucursal es obligatorio.");
        }
        String nombre = exigirTexto(sucursal.getNombreSucursal(), "El nombre de la sucursal", 100);
        boolean existente = inventarioOutputPort.obtenerTodasLasSucursales().stream()
                .anyMatch(actual -> actual.getNombreSucursal().equalsIgnoreCase(nombre));
        if (existente) {
            throw new IllegalArgumentException("Ya existe una sucursal con ese nombre.");
        }
        sucursal.setNombreSucursal(nombre);
        return inventarioOutputPort.guardarSucursal(sucursal);
    }

    @Override
    public List<Proveedor> listarProveedores() {
        return inventarioOutputPort.obtenerTodosLosProveedores();
    }
}
