package com.farmacia.fatifarma.inventario.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioUseCaseTest {

    @Test
    void actualizaUnProductoExistenteConElMismoId() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(7L);
        when(outputPort.buscarProductoPorId(7L)).thenReturn(Optional.of(new Producto()));
        when(outputPort.guardarProducto(producto)).thenReturn(producto);

        assertSame(producto, useCase.actualizarProducto(producto));
        verify(outputPort).guardarProducto(producto);
    }

    @Test
    void rechazaLaActualizacionDeUnProductoInexistente() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(99L);
        when(outputPort.buscarProductoPorId(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.actualizarProducto(producto));

        assertEquals("No se encontró el medicamento que intentas modificar.", error.getMessage());
    }

    @Test
    void actualizaUnLoteExistenteConElMismoId() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(12L);
        when(outputPort.buscarLotePorId(12L)).thenReturn(Optional.of(new Lote()));
        when(outputPort.guardarLote(lote)).thenReturn(lote);

        assertSame(lote, useCase.actualizarLote(lote));
        verify(outputPort).guardarLote(lote);
    }

    @Test
    void rechazaLaActualizacionDeUnLoteInexistente() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(99L);
        when(outputPort.buscarLotePorId(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.actualizarLote(lote));

        assertEquals("No se encontró el lote que intentas modificar.", error.getMessage());
    }

    @Test
    void rechazaUnProductoConNombreEnBlanco() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setNombre("   ");

        assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));
    }

    @Test
    void rechazaUnLoteSinCodigo() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(null);
        lote.setCodigoLote("  ");

        assertThrows(IllegalArgumentException.class, () -> useCase.ingresarLote(lote));
    }

    @Test
    void rechazaUnaCategoriaSinNombre() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);

        assertThrows(IllegalArgumentException.class, () -> useCase.registrarCategoria(Categoria.builder().nombreCategoria(" ").build()));
    }

    @Test
    void rechazaUnProveedorSinCorreo() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Proveedor proveedor = Proveedor.builder().ruc("12345678901").razonsocial("Distribuidora").telefono("123456789").email(" ").build();

        assertThrows(IllegalArgumentException.class, () -> useCase.registrarProveedor(proveedor));
    }

    private static Producto productoValido(Long id) {
        return Producto.builder()
                .id(id)
                .categoria(Categoria.builder().id(1L).build())
                .nombre("Paracetamol")
                .formaFarmaceutica("Tableta")
                .presentacion("Caja x 10")
                .unidadInventario("Caja")
                .unidadStock("Tableta")
                .stockMinimo(2)
                .fiscalizadoDigemid(false)
                .registroSanitario("RS-01")
                .codigoMedicamento("MED-01")
                .build();
    }

    private static Lote loteValido(Long id) {
        return Lote.builder()
                .id(id)
                .producto(Producto.builder().id(1L).build())
                .sucursal(Sucursal.builder().id(2L).build())
                .proveedor(Proveedor.builder().id(3L).build())
                .codigoLote("LOTE-01")
                .cantidad(5)
                .precioVenta(10.0)
                .fechaVencimiento(LocalDate.now().plusYears(1))
                .usuarioRegistro("administrador")
                .build();
    }
}