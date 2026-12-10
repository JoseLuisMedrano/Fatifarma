package com.farmacia.fatifarma.inventario.domain.service;

import com.farmacia.fatifarma.inventario.domain.model.Lote;
import com.farmacia.fatifarma.inventario.domain.model.Categoria;
import com.farmacia.fatifarma.inventario.domain.model.Producto;
import com.farmacia.fatifarma.inventario.domain.model.Proveedor;
import com.farmacia.fatifarma.inventario.domain.model.Sucursal;
import com.farmacia.fatifarma.inventario.ports.out.InventarioOutputPort;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InventarioUseCaseTest {

    private static final com.farmacia.fatifarma.seguridad.domain.model.Actor TECNICA =
            new com.farmacia.fatifarma.seguridad.domain.model.Actor(7L, "tecnica@fatifarma.pe", "TECNICA");
    private static final com.farmacia.fatifarma.seguridad.domain.model.Actor PROPIETARIO =
            new com.farmacia.fatifarma.seguridad.domain.model.Actor(1L, "propietario@fatifarma.pe", "PROPIETARIO");

    private static final List<Integer> CANTIDADES_NEGATIVAS =
            List.of(-1, -2, -40, -999, -100000, Integer.MIN_VALUE);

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
        when(outputPort.buscarProductoPorId(1L)).thenReturn(Optional.of(productoValido(1L)));
        when(outputPort.guardarLote(lote)).thenReturn(lote);

        assertSame(lote, useCase.actualizarLote(lote, PROPIETARIO));
        verify(outputPort).guardarLote(lote);
    }

    @Test
    void rechazaLaActualizacionDeUnLoteInexistente() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(99L);
        when(outputPort.buscarLotePorId(99L)).thenReturn(Optional.empty());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.actualizarLote(lote, PROPIETARIO));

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

        assertThrows(IllegalArgumentException.class, () -> useCase.ingresarLote(lote, TECNICA));
    }

    @Test
    void rechazaUnLoteConFechaDeVencimientoPasada() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(null);
        lote.setFechaVencimiento(LocalDate.now().minusDays(1));
        when(outputPort.buscarProductoPorId(1L)).thenReturn(Optional.of(productoValido(1L)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> useCase.ingresarLote(lote, TECNICA));

        assertEquals("No se puede registrar un lote con fecha de vencimiento vencida.", error.getMessage());
        verify(outputPort, never()).guardarLote(any());
    }

    @Test
    void rechazaUnaCategoriaSinNombre() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);

        assertThrows(IllegalArgumentException.class, () -> useCase.registrarCategoria(Categoria.builder().nombreCategoria(" ").build()));
    }

    @Test
    void registraUnaSucursalConNombreNormalizado() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Sucursal sucursal = Sucursal.builder().nombreSucursal("  Fatifarma Centro  ").build();
        when(outputPort.obtenerTodasLasSucursales()).thenReturn(List.of());
        when(outputPort.guardarSucursal(sucursal)).thenReturn(sucursal);

        assertSame(sucursal, useCase.registrarSucursal(sucursal, PROPIETARIO));
        assertEquals("Fatifarma Centro", sucursal.getNombreSucursal());
        verify(outputPort).guardarSucursal(sucursal);
    }

    @Test
    void rechazaUnaSucursalConNombreDuplicadoSinDistinguirMayusculas() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        when(outputPort.obtenerTodasLasSucursales()).thenReturn(List.of(
                Sucursal.builder().nombreSucursal("Fatifarma Centro").build()
        ));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.registrarSucursal(
                Sucursal.builder().nombreSucursal(" fatifarma CENTRO ").build(), PROPIETARIO));

        assertEquals("Ya existe una sucursal con ese nombre.", error.getMessage());
        verify(outputPort, never()).guardarSucursal(any());
    }

    @Test
    void soloElPropietarioPuedeRegistrarUnaSucursal() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);

        assertThrows(com.farmacia.fatifarma.seguridad.domain.model.AccesoDenegadoException.class, () ->
                useCase.registrarSucursal(Sucursal.builder().nombreSucursal("Fatifarma Centro").build(), TECNICA));

        verify(outputPort, never()).guardarSucursal(any());
    }

    @Test
    void rechazaUnProveedorSinCorreo() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Proveedor proveedor = Proveedor.builder().ruc("12345678901").razonsocial("Distribuidora").telefono("123456789").email(" ").build();

        assertThrows(IllegalArgumentException.class, () -> useCase.registrarProveedor(proveedor));
    }

    @Test
    void rechazaUnProveedorConRucInvalido() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Proveedor proveedor = Proveedor.builder()
                .ruc("12345678901")
                .razonsocial("Distribuidora")
                .telefono("123456789")
                .email("ventas@distribuidora.pe")
                .build();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> useCase.registrarProveedor(proveedor));

        assertEquals("Error: ingresa un RUC comercial válido.", error.getMessage());
        verify(outputPort, never()).guardarProveedor(any());
    }

    @Test
    void rechazaUnidadesPorBlisterMenosCuarenta() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setUnidadesPorBlister(-40);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));

        assertEquals("Las unidades por blíster deben ser mayores a cero.", error.getMessage());
        verify(outputPort, never()).guardarProducto(any());
    }

    @Test
    void rechazaUnidadesPorCajaMenosCuarenta() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setUnidadesPorCaja(-40);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));

        assertEquals("Las unidades por caja deben ser mayores a cero.", error.getMessage());
        verify(outputPort, never()).guardarProducto(any());
    }

    @Test
    void rechazaUnProductoConUnidadesPorBlisterNegativas() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setUnidadesPorBlister(-10);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));

        assertEquals("Las unidades por blíster deben ser mayores a cero.", error.getMessage());
        verify(outputPort, never()).guardarProducto(any());
    }

    @Test
    void rechazaUnProductoConUnidadesPorCajaNegativas() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setUnidadesPorCaja(-100);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));

        assertEquals("Las unidades por caja deben ser mayores a cero.", error.getMessage());
        verify(outputPort, never()).guardarProducto(any());
    }

    @Test
    void rechazaUnProductoConCeroUnidadesPorBlister() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setUnidadesPorBlister(0);

        assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));
        verify(outputPort, never()).guardarProducto(any());
    }

    @Test
    void rechazaUnProductoConStockMinimoNegativo() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setStockMinimo(-1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(producto));

        assertEquals("El stock mínimo debe ser cero o mayor.", error.getMessage());
        verify(outputPort, never()).guardarProducto(any());
    }

    @Test
    void aceptaUnProductoSinUnidadesPorBlisterNiCaja() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        when(outputPort.guardarProducto(producto)).thenReturn(producto);

        assertSame(producto, useCase.registrarProducto(producto));
        verify(outputPort).guardarProducto(producto);
    }

    @Test
    void aceptaUnProductoConUnidadesPositivas() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Producto producto = productoValido(null);
        producto.setUnidadesPorBlister(10);
        producto.setUnidadesPorCaja(100);
        when(outputPort.guardarProducto(producto)).thenReturn(producto);

        assertSame(producto, useCase.registrarProducto(producto));
        verify(outputPort).guardarProducto(producto);
    }

    @Test
    void rechazaUnLoteConCantidadNegativa() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(null);
        lote.setCantidad(-5);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.ingresarLote(lote, TECNICA));

        assertEquals("La cantidad del lote debe ser mayor a cero.", error.getMessage());
        verify(outputPort, never()).guardarLote(any());
    }

    @Test
    void rechazaUnLoteConCantidadCero() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(null);
        lote.setCantidad(0);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> useCase.ingresarLote(lote, TECNICA));

        assertEquals("La cantidad del lote debe ser mayor a cero.", error.getMessage());
        verify(outputPort, never()).guardarLote(any());
    }

    @Test
    void rechazaUnLoteConPrecioDeVentaCero() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(null);
        lote.setPrecioVenta(BigDecimal.ZERO);
        when(outputPort.buscarProductoPorId(1L)).thenReturn(Optional.of(productoValido(1L)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> useCase.ingresarLote(lote, TECNICA));

        assertEquals("El precio por unidad debe ser mayor a cero.", error.getMessage());
        verify(outputPort, never()).guardarLote(any());
    }

    @Test
    void rechazaUnLoteConPrecioDeVentaNegativo() {
        InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
        InventarioUseCase useCase = new InventarioUseCase(outputPort);
        Lote lote = loteValido(null);
        lote.setPrecioVenta(new BigDecimal("-0.01"));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> useCase.ingresarLote(lote, TECNICA));

        assertEquals("El precio por unidad debe ser mayor a cero.", error.getMessage());
        verify(outputPort, never()).guardarLote(any());
    }

    @Test
    void rechazaCualquierCantidadNegativaAlRegistrarUnProducto() {
        for (Integer negativo : CANTIDADES_NEGATIVAS) {
            Producto blister = productoValido(null);
            Producto caja = productoValido(null);
            Producto stock = productoValido(null);
            InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
            InventarioUseCase useCase = new InventarioUseCase(outputPort);
            blister.setUnidadesPorBlister(negativo);
            caja.setUnidadesPorCaja(negativo);
            stock.setStockMinimo(negativo);

            assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(blister),
                    "Debe rechazar unidades por blíster " + negativo);
            assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(caja),
                    "Debe rechazar unidades por caja " + negativo);
            assertThrows(IllegalArgumentException.class, () -> useCase.registrarProducto(stock),
                    "Debe rechazar stock mínimo " + negativo);
            verify(outputPort, never()).guardarProducto(any());
        }
    }

    @Test
    void rechazaCualquierCantidadNegativaAlEditarUnProducto() {
        for (Integer negativo : CANTIDADES_NEGATIVAS) {
            Producto producto = productoValido(5L);
            producto.setUnidadesPorBlister(negativo);
            InventarioOutputPort outputPort = mock(InventarioOutputPort.class);
            InventarioUseCase useCase = new InventarioUseCase(outputPort);
            when(outputPort.buscarProductoPorId(5L)).thenReturn(Optional.of(new Producto()));

            assertThrows(IllegalArgumentException.class, () -> useCase.actualizarProducto(producto),
                    "Debe rechazar unidades por blíster " + negativo);
            verify(outputPort, never()).guardarProducto(any());
        }
    }

    @Test
    void rechazaCualquierCantidadNegativaEnUnLote() {
        for (Integer negativo : CANTIDADES_NEGATIVAS) {
            Producto producto = productoValido(null);
            producto.setStockMinimo(negativo);
            assertThrows(IllegalArgumentException.class,
                    () -> new InventarioUseCase(mock(InventarioOutputPort.class)).registrarProducto(producto),
                    "Debe rechazar stock mínimo " + negativo);

            Lote lote = loteValido(null);
            lote.setCantidad(negativo);
            assertThrows(IllegalArgumentException.class,
                    () -> new InventarioUseCase(mock(InventarioOutputPort.class)).ingresarLote(lote, TECNICA),
                    "Debe rechazar cantidad de lote " + negativo);
        }
        for (BigDecimal precioNegativo : List.of(
                new BigDecimal("-0.01"), new BigDecimal("-1.00"),
                new BigDecimal("-40.00"), new BigDecimal("-99999.00"))) {
            Lote lote = loteValido(null);
            lote.setPrecioVenta(precioNegativo);
            assertThrows(IllegalArgumentException.class,
                    () -> new InventarioUseCase(mock(InventarioOutputPort.class)).ingresarLote(lote, TECNICA),
                    "Debe rechazar precio de venta " + precioNegativo);
        }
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
                .precioVenta(new BigDecimal("10.00"))
                .fechaVencimiento(LocalDate.now().plusYears(1))
                .usuarioRegistro("administrador")
                .build();
    }
}